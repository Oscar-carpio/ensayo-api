package com.ensayo.api.live;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ensayo.api.TestcontainersConfiguration;
import com.jayway.jsonpath.JsonPath;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.WebSocket;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;

// De punta a punta: servidor de verdad en un puerto, dos "móviles" con el cliente
// WebSocket que trae Java (java.net.http) y la base de datos de Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class LiveWebSocketTest {

    private static final long TIMEOUT_S = 5;

    @LocalServerPort
    private int port;

    private final HttpClient http = HttpClient.newHttpClient();

    @Test
    void elMusicoSigueAlLiderEnTiempoReal() throws Exception {
        Band band = createBand();

        Client lider = connect(band.ownerToken(), band.setlistId());
        Client musico = connect(band.memberToken(), band.setlistId());
        lider.next(); // estado al entrar
        lider.next(); // entra el músico
        musico.next();

        lider.send("{\"type\":\"START\",\"songId\":\"cancion-1\"}");
        String state = musico.next();
        assertThat(JsonPath.<Boolean>read(state, "$.live")).isTrue();
        assertThat(JsonPath.<String>read(state, "$.songId")).isEqualTo("cancion-1");
        assertThat(JsonPath.<String>read(state, "$.leaderName")).isEqualTo("Ana");
        assertThat(JsonPath.<Boolean>read(state, "$.youLead")).isFalse();

        lider.send("{\"type\":\"GOTO\",\"songId\":\"cancion-2\"}");
        lider.next(); // su propio START
        assertThat(JsonPath.<String>read(musico.next(), "$.songId")).isEqualTo("cancion-2");

        // GET /api/live: el músico ve el directo para poder "Unirse"
        String live = get("/api/live", band.memberToken());
        assertThat(JsonPath.<String>read(live, "$[0].setlistName")).isEqualTo("Domingo");
        assertThat(JsonPath.<String>read(live, "$[0].leader.name")).isEqualTo("Ana");
        assertThat(JsonPath.<Boolean>read(live, "$[0].youLead")).isFalse();
        assertThat(JsonPath.<Boolean>read(live, "$[0].yours")).isFalse();
        assertThat(JsonPath.<Boolean>read(get("/api/live", band.ownerToken()), "$[0].yours")).isTrue();

        // El músico (VIEWER) no puede mover a los demás
        musico.send("{\"type\":\"GOTO\",\"songId\":\"cancion-9\"}");
        assertThat(JsonPath.<String>read(musico.next(), "$.type")).isEqualTo("ERROR");

        lider.close();
        musico.close();
    }

    @Test
    void sinTokenNoHayConexion() {
        assertThatThrownBy(() -> connect(null, UUID.randomUUID()))
                .isInstanceOf(ExecutionException.class);
    }

    @Test
    void unDesconocidoNoPuedeEntrarEnElSetlist() throws Exception {
        Band band = createBand();
        String intruso = register("intruso-" + UUID.randomUUID() + "@example.com", "Intruso");

        assertThatThrownBy(() -> connect(intruso, band.setlistId()))
                .isInstanceOf(ExecutionException.class);
        assertThat(get("/api/live", intruso)).isEqualTo("[]");
    }

    // ---------- preparar datos por HTTP, como lo haría la app ----------

    private record Band(String ownerToken, String memberToken, UUID setlistId) {
    }

    // Ana crea el setlist "Domingo", invita a Pepe y Pepe acepta
    private Band createBand() throws Exception {
        String suffix = UUID.randomUUID().toString();
        String ana = register("ana-" + suffix + "@example.com", "Ana");
        String pepe = register("pepe-" + suffix + "@example.com", "Pepe");
        String pepeId = JsonPath.read(get("/api/me", pepe), "$.id");
        UUID setlistId = UUID.randomUUID();

        send("PUT", "/api/setlists/" + setlistId, ana, "{\"name\":\"Domingo\",\"items\":[]}");
        send("PUT", "/api/setlists/" + setlistId + "/members/" + pepeId, ana, "{\"role\":\"VIEWER\"}");
        send("POST", "/api/invitations/" + setlistId + "/accept", pepe, null);
        return new Band(ana, pepe, setlistId);
    }

    private String register(String email, String name) throws Exception {
        String body = send("POST", "/api/auth/register", null, """
                {"email":"%s","password":"secreto123","displayName":"%s"}
                """.formatted(email, name));
        return "Bearer " + JsonPath.read(body, "$.token");
    }

    private String get(String path, String token) throws Exception {
        return send("GET", path, token, null);
    }

    private String send(String method, String path, String token, String json) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .method(method, json == null
                        ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(json))
                .header("Content-Type", "application/json");
        if (token != null) {
            request.header("Authorization", token);
        }
        HttpResponse<String> response = http.send(request.build(), HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).as(method + " " + path).isBetween(200, 299);
        return response.body();
    }

    // ---------- un "móvil" conectado por WebSocket ----------

    private Client connect(String token, UUID setlistId) throws Exception {
        Client client = new Client();
        WebSocket.Builder builder = http.newWebSocketBuilder();
        if (token != null) {
            builder.header("Authorization", token);
        }
        client.socket = builder
                .buildAsync(URI.create("ws://localhost:" + port + "/ws/live?setlistId=" + setlistId), client)
                .get(TIMEOUT_S, TimeUnit.SECONDS);
        return client;
    }

    private static final class Client implements WebSocket.Listener {

        private final BlockingQueue<String> messages = new LinkedBlockingQueue<>();
        private final StringBuilder partial = new StringBuilder();
        private WebSocket socket;

        @Override
        public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
            partial.append(data);
            if (last) {
                messages.add(partial.toString());
                partial.setLength(0);
            }
            webSocket.request(1);
            return null;
        }

        void send(String json) {
            socket.sendText(json, true).join();
        }

        String next() throws InterruptedException {
            String message = messages.poll(TIMEOUT_S, TimeUnit.SECONDS);
            assertThat(message).as("mensaje del servidor").isNotNull();
            return message;
        }

        void close() {
            socket.sendClose(WebSocket.NORMAL_CLOSURE, "adiós").join();
        }
    }
}
