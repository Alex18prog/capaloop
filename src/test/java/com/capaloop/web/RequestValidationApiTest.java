package com.capaloop.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Confirma que la API rechaza payloads invalidos con 400 y un cuerpo que
 * dice que campo fallo y por que, sin depender de que Angular (u otro
 * cliente) valide antes de llamar.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class RequestValidationApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @WithMockUser(username = "reporter1", roles = "REPORTER")
    void crearNonConformanceConTituloVacioEsRechazada() throws Exception {
        String body = """
                {"title":"","description":"Diametro fuera de rango","severity":"HIGH"}
                """;

        mockMvc.perform(post("/api/nonconformances")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.title").exists());
    }

    @Test
    @WithMockUser(username = "reporter1", roles = "REPORTER")
    void crearNonConformanceSinSeveridadEsRechazada() throws Exception {
        String body = """
                {"title":"Pieza fuera de tolerancia","description":"Diametro fuera de rango"}
                """;

        mockMvc.perform(post("/api/nonconformances")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.severity").exists());
    }

    @Test
    @WithMockUser(username = "deptowner1", roles = "DEPARTMENT_OWNER")
    void crearCapaSinNingunaNonConformanceVinculadaEsRechazada() throws Exception {
        String body = """
                {"nonConformanceIds":[],"rootCauseAnalysis":"Causa raiz","proposedAction":"Accion","assignedTo":"deptowner1","dueDate":"2026-09-01"}
                """;

        mockMvc.perform(post("/api/capas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.nonConformanceIds").exists());
    }

    @Test
    @WithMockUser(username = "deptowner1", roles = "DEPARTMENT_OWNER")
    void crearCapaConAnalisisDeCausaRaizVacioEsRechazada() throws Exception {
        String body = """
                {"nonConformanceIds":["nc-1"],"rootCauseAnalysis":"   ","proposedAction":"Accion","assignedTo":"deptowner1","dueDate":"2026-09-01"}
                """;

        mockMvc.perform(post("/api/capas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.rootCauseAnalysis").exists());
    }
}
