package com.ensayo.api.sharing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ensayo.api.TestcontainersConfiguration;
import com.jayway.jsonpath.JsonPath;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

// Prueba "de punta a punta" por HTTP, como lo haría la app: JSON de verdad y token de verdad
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Transactional
class SharingHttpTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void liderCompartePorEmailYElMusicoLoVe() throws Exception {
        String lider = register("lider@example.com", "Lidia", "[\"VOZ\",\"GUITARRA\"]");
        String musico = register("bajo@example.com", "Mario", "[\"BAJO\"]");

        // El líder crea una canción y un setlist con ella
        UUID songId = UUID.randomUUID();
        mvc.perform(put("/api/songs/" + songId).header("Authorization", lider)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Amazing Grace","musicalKey":"G","content":"[G]Amazing grace"}
                                """))
                .andExpect(status().isOk());
        UUID setlistId = UUID.randomUUID();
        mvc.perform(put("/api/setlists/" + setlistId).header("Authorization", lider)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Domingo","items":[{"songId":"%s","semitones":2}]}
                                """.formatted(songId)))
                .andExpect(status().isOk());

        // Busca al músico por su email y se queda con su id
        String found = mvc.perform(get("/api/users/search").param("q", "bajo@example.com")
                        .header("Authorization", lider))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].displayName").value("Mario"))
                .andExpect(jsonPath("$[0].maskedEmail").value("ba***@example.com"))
                .andExpect(jsonPath("$[0].instruments[0]").value("BAJO"))
                .andReturn().getResponse().getContentAsString();
        String musicoId = JsonPath.read(found, "$[0].id");

        mvc.perform(put("/api/setlists/" + setlistId + "/members/" + musicoId).header("Authorization", lider))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].displayName").value("Mario"))
                .andExpect(jsonPath("$[0].role").value("VIEWER"));

        // El músico lo ve en "compartidos conmigo", con la canción completa
        mvc.perform(get("/api/shared/setlists").header("Authorization", musico))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Domingo"))
                .andExpect(jsonPath("$[0].owner.displayName").value("Lidia"))
                .andExpect(jsonPath("$[0].songs[0].semitones").value(2))
                .andExpect(jsonPath("$[0].songs[0].song.title").value("Amazing Grace"));

        // ...pero no puede editarlo: para él ese setlist "no existe"
        mvc.perform(put("/api/setlists/" + setlistId).header("Authorization", musico)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Hackeado\",\"items\":[]}"))
                .andExpect(status().isNotFound());
        mvc.perform(put("/api/shared/setlists/" + setlistId).header("Authorization", musico)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Hackeado\",\"items\":[]}"))
                .andExpect(status().isNotFound());

        // El líder lo hace EDITOR (mismo PUT, ahora con cuerpo) y ya puede cambiar el tono
        mvc.perform(put("/api/setlists/" + setlistId + "/members/" + musicoId).header("Authorization", lider)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"EDITOR\"}"))
                .andExpect(jsonPath("$[0].role").value("EDITOR"));
        mvc.perform(put("/api/shared/setlists/" + setlistId).header("Authorization", musico)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Domingo","items":[{"songId":"%s","semitones":-1}]}
                                """.formatted(songId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.myRole").value("EDITOR"))
                .andExpect(jsonPath("$.songs[0].semitones").value(-1));
    }

    @Test
    void perfilSeLeeYSeCambia() throws Exception {
        String token = register("ana@example.com", null, null);

        mvc.perform(get("/api/me").header("Authorization", token))
                .andExpect(jsonPath("$.displayName").value("ana"))
                .andExpect(jsonPath("$.email").value("ana@example.com"));

        mvc.perform(put("/api/me").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"displayName\":\"Ana\",\"instruments\":[\"TECLADO\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.instruments[0]").value("TECLADO"));

        // Instrumento que no existe -> 400
        mvc.perform(put("/api/me").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"displayName\":\"Ana\",\"instruments\":[\"KAZOO\"]}"))
                .andExpect(status().isBadRequest());
    }

    private String register(String email, String name, String instrumentsJson) throws Exception {
        String body = name == null
                ? "{\"email\":\"%s\",\"password\":\"supersecreta\"}".formatted(email)
                : "{\"email\":\"%s\",\"password\":\"supersecreta\",\"displayName\":\"%s\",\"instruments\":%s}"
                .formatted(email, name, instrumentsJson);
        String json = mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String token = JsonPath.read(json, "$.token");
        assertThat(token).isNotBlank();
        return "Bearer " + token;
    }
}