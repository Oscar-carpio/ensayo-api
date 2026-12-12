package com.ensayo.api.live;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

// La lógica del directo, sin WebSocket ni base de datos: conexiones "de mentira"
// que apuntan lo que reciben, y un reloj que adelantamos a mano
class LiveRegistryTest {

    private static final UUID SETLIST = UUID.randomUUID();

    private MutableClock clock;
    private LiveRegistry registry;

    private FakeConnection lider;
    private FakeConnection musico;

    @BeforeEach
    void setUp() {
        clock = new MutableClock();
        registry = new LiveRegistry(clock);
        lider = new FakeConnection("c1", participant("Ana", true));
        musico = new FakeConnection("c2", participant("Pepe", false));
    }

    @Test
    void alEntrarRecibesElEstadoSinDirecto() {
        send(registry.join(SETLIST, musico));

        LiveState state = musico.lastState();
        assertThat(state.live()).isFalse();
        assertThat(state.musicians()).extracting(LiveMusician::name).containsExactly("Pepe");
        assertThat(state.canLead()).isFalse();
    }

    @Test
    void elLiderEmpiezaYLosDemasVenLaMismaCancion() {
        send(registry.join(SETLIST, lider));
        send(registry.join(SETLIST, musico));

        send(registry.handle(SETLIST, lider, new LiveCommand("START", "song-1")));

        assertThat(musico.lastState().live()).isTrue();
        assertThat(musico.lastState().songId()).isEqualTo("song-1");
        assertThat(musico.lastState().leaderName()).isEqualTo("Ana");
        assertThat(musico.lastState().youLead()).isFalse();
        assertThat(lider.lastState().youLead()).isTrue();
    }

    @Test
    void cambiarDeCancionLlegaATodos() {
        startWithBoth();

        send(registry.handle(SETLIST, lider, new LiveCommand("GOTO", "song-2")));

        assertThat(musico.lastState().songId()).isEqualTo("song-2");
        assertThat(lider.lastState().songId()).isEqualTo("song-2");
    }

    @Test
    void irALaMismaCancionNoMandaNada() {
        startWithBoth();
        int before = musico.received.size();

        send(registry.handle(SETLIST, lider, new LiveCommand("GOTO", "song-1")));

        assertThat(musico.received).hasSize(before);
    }

    @Test
    void unMusicoSinPermisoNoPuedeDirigir() {
        send(registry.join(SETLIST, musico));

        send(registry.handle(SETLIST, musico, new LiveCommand("START", "song-1")));

        assertThat(musico.lastError()).contains("Solo el dueño");
        assertThat(registry.activeSessions()).isEmpty();
    }

    @Test
    void elSeguidorNoPuedeCambiarLaCancion() {
        startWithBoth();

        send(registry.handle(SETLIST, musico, new LiveCommand("GOTO", "song-9")));

        assertThat(musico.lastError()).contains("Solo el líder");
        assertThat(lider.lastState().songId()).isEqualTo("song-1");
    }

    @Test
    void siYaHayLiderOtroEditorNoPuedeQuitarselo() {
        FakeConnection editor = new FakeConnection("c3", participant("Luis", true));
        startWithBoth();
        send(registry.join(SETLIST, editor));

        send(registry.handle(SETLIST, editor, new LiveCommand("START", "song-5")));

        assertThat(editor.lastError()).contains("Ana ya está dirigiendo");
    }

    @Test
    void terminarAvisaATodos() {
        startWithBoth();

        send(registry.handle(SETLIST, lider, new LiveCommand("END", null)));

        assertThat(musico.lastState().live()).isFalse();
        assertThat(registry.activeSessions()).isEmpty();
    }

    @Test
    void mensajeDesconocidoDaError() {
        send(registry.join(SETLIST, lider));

        send(registry.handle(SETLIST, lider, new LiveCommand("BAILAR", null)));

        assertThat(lider.lastError()).contains("BAILAR");
    }

    @Test
    void siElLiderSeDesconectaLosDemasLoVenYPuedeVolver() {
        startWithBoth();

        send(registry.leave(SETLIST, lider));
        assertThat(musico.lastState().live()).isTrue();
        assertThat(musico.lastState().leaderOnline()).isFalse();

        // Vuelve con otra conexión (el móvil se reconecta) y repite START
        FakeConnection otraVez = new FakeConnection("c9", lider.participant());
        send(registry.join(SETLIST, otraVez));
        send(registry.handle(SETLIST, otraVez, new LiveCommand("START", "song-3")));

        assertThat(musico.lastState().leaderOnline()).isTrue();
        assertThat(musico.lastState().songId()).isEqualTo("song-3");
    }

    @Test
    void siElLiderNoVuelveEn10MinutosSeAcaba() {
        startWithBoth();
        send(registry.leave(SETLIST, lider));

        clock.advance(Duration.ofMinutes(9));
        send(registry.expireAbandoned());
        assertThat(musico.lastState().live()).isTrue();

        clock.advance(Duration.ofMinutes(1));
        send(registry.expireAbandoned());
        assertThat(musico.lastState().live()).isFalse();
    }

    @Test
    void siSeVanTodosLaSalaDesaparece() {
        startWithBoth();

        send(registry.leave(SETLIST, musico));
        send(registry.leave(SETLIST, lider));

        assertThat(registry.activeSessions()).isEmpty();
    }

    @Test
    void elMismoMusicoConDosMovilesCuentaUnaVez() {
        FakeConnection tablet = new FakeConnection("c4", musico.participant());
        startWithBoth();
        send(registry.join(SETLIST, tablet));

        assertThat(lider.lastState().musicians()).hasSize(2);
        assertThat(registry.activeSessions().getFirst().musicians()).isEqualTo(2);
    }

    @Test
    void sinCancionNoSePuedeEmpezar() {
        send(registry.join(SETLIST, lider));

        send(registry.handle(SETLIST, lider, new LiveCommand("START", " ")));

        assertThat(lider.lastError()).contains("Falta la canción");
    }

    // ---------- ayudantes ----------

    private void startWithBoth() {
        send(registry.join(SETLIST, lider));
        send(registry.join(SETLIST, musico));
        send(registry.handle(SETLIST, lider, new LiveCommand("START", "song-1")));
    }

    // Hace lo mismo que el handler: entrega cada mensaje a su conexión
    private static void send(List<Delivery> deliveries) {
        deliveries.forEach(d -> d.to().send(d.event()));
    }

    private static LiveParticipant participant(String name, boolean canLead) {
        return new LiveParticipant(UUID.randomUUID(), name, null, canLead);
    }

    private record FakeConnection(String id, LiveParticipant participant, List<LiveEvent> received)
            implements LiveConnection {

        FakeConnection(String id, LiveParticipant participant) {
            this(id, participant, new ArrayList<>());
        }

        @Override
        public void send(LiveEvent event) {
            received.add(event);
        }

        LiveState lastState() {
            return received.reversed().stream()
                    .filter(LiveState.class::isInstance).map(LiveState.class::cast)
                    .findFirst().orElseThrow();
        }

        String lastError() {
            LiveEvent last = received.getLast();
            assertThat(last).isInstanceOf(LiveError.class);
            return ((LiveError) last).message();
        }
    }

    private static final class MutableClock extends Clock {

        private Instant now = Instant.parse("2026-12-12T20:00:00Z");

        void advance(Duration duration) {
            now = now.plus(duration);
        }

        @Override
        public Instant instant() {
            return now;
        }

        @Override
        public ZoneOffset getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }
    }
}
