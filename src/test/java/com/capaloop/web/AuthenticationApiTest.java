package com.capaloop.web;

import com.capaloop.dto.LoginRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Cubre el flujo de login + JWT de principio a fin: login valido devuelve
 * un token utilizable, login invalido se rechaza con 401, y los
 * endpoints protegidos exigen un token valido (ausente/invalido -> 401).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AuthenticationApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void loginConCredencialesValidasDevuelveUnJwtConElRol() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("qm1", "password123"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.username").value("qm1"))
                .andExpect(jsonPath("$.role").value("QUALITY_MANAGER"))
                .andExpect(jsonPath("$.expiresAt").isNotEmpty());
    }

    @Test
    void loginConContrasenaIncorrectaEsRechazado() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("qm1", "esto-no-es"))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void loginConUsuarioInexistenteEsRechazado() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("no-existe", "password123"))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void elJwtDevueltoPorLoginFuncionaEnUnaPeticionAutenticadaPosterior() throws Exception {
        String token = login("reporter1", "password123");

        mockMvc.perform(get("/api/nonconformances")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void unEndpointProtegidoSinTokenDevuelve401() throws Exception {
        mockMvc.perform(get("/api/nonconformances"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unEndpointProtegidoConTokenInvalidoDevuelve401() throws Exception {
        mockMvc.perform(get("/api/nonconformances")
                        .header("Authorization", "Bearer esto-no-es-un-jwt-valido"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unEndpointProtegidoConTokenDeOtraFirmaDevuelve401() throws Exception {
        // Un JWT con forma valida (header.payload.signature) pero firmado con otra clave:
        // debe fallar la verificacion de firma igual que uno corrupto.
        String bogusToken = "eyJhbGciOiJIUzI1NiJ9."
                + "eyJzdWIiOiJxbTEiLCJyb2xlIjoiUVVBTElUWV9NQU5BR0VSIn0."
                + "ZmFrZS1zaWduYXR1cmUtcXVlLW5vLXZhbGUtbmFkYQ";

        mockMvc.perform(get("/api/nonconformances")
                        .header("Authorization", "Bearer " + bogusToken))
                .andExpect(status().isUnauthorized());
    }

    private String login(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest(username, password))))
                .andExpect(status().isOk())
                .andReturn();

        String body = result.getResponse().getContentAsString();
        String token = objectMapper.readTree(body).get("token").asText();
        assertThat(token).isNotBlank();
        return token;
    }
}
