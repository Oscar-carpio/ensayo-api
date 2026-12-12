package com.ensayo.api.user;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ensayo.api.TestcontainersConfiguration;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

// Guía 25: el perfil por HTTP, con el mismo JSON que manda la app
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Transactional
class ProfileHttpTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void guardarYLeerPerfilCompleto() throws Exception {
        String token = register("ana@example.com");

        mvc.perform(put("/api/me").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"displayName":"Ana","instruments":["VOZ"],
                                 "avatar":"MICRO","bio":"Canto en el coro","city":"Sevilla"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.avatar").value("MICRO"));

        mvc.perform(get("/api/me").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.displayName").value("Ana"))
                .andExpect(jsonPath("$.avatar").value("MICRO"))
                .andExpect(jsonPath("$.bio").value("Canto en el coro"))
                .andExpect(jsonPath("$.city").value("Sevilla"));
    }

    @Test
    void cuentaNuevaEmpiezaSinAvatar() throws Exception {
        String token = register("pedro@example.com");

        mvc.perform(get("/api/me").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.avatar").isEmpty())
                .andExpect(jsonPath("$.bio").isEmpty());
    }

    @Test
    void avatarDesconocidoDa400() throws Exception {
        String token = register("ana@example.com");

        mvc.perform(put("/api/me").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"displayName":"Ana","instruments":[],"avatar":"DRAGON"}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void bioDemasiadoLargaDa400() throws Exception {
        String token = register("ana@example.com");
        String bio = "a".repeat(161);

        mvc.perform(put("/api/me").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"displayName":"Ana","instruments":[],"bio":"%s"}
                                """.formatted(bio)))
                .andExpect(status().isBadRequest());
    }

    private String register(String email) throws Exception {
        String json = mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"password\":\"supersecreta\"}".formatted(email)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return "Bearer " + JsonPath.read(json, "$.token");
    }
}