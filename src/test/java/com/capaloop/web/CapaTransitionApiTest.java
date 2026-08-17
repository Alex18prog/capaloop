package com.capaloop.web;

import com.capaloop.domain.Capa;
import com.capaloop.domain.CapaStatus;
import com.capaloop.domain.EntityType;
import com.capaloop.domain.NonConformance;
import com.capaloop.domain.Severity;
import com.capaloop.dto.TransitionRequest;
import com.capaloop.persistence.AuditLogRepository;
import com.capaloop.persistence.CapaRepository;
import com.capaloop.persistence.NonConformanceRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests de integracion end-to-end (MockMvc + Spring Security real +
 * base de datos H2 real) de las transiciones de CAPA por la API.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CapaTransitionApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CapaRepository capaRepository;

    @Autowired
    private NonConformanceRepository nonConformanceRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Test
    @WithMockUser(username = "qm2", roles = "QUALITY_MANAGER")
    void aprobarUnaCapaConElRolCorrectoTieneExitoYGeneraAuditEntry() throws Exception {
        Capa capa = persistCapa("reporter1", CapaStatus.SUBMITTED);

        mockMvc.perform(post("/api/capas/{id}/transitions", capa.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new TransitionRequest("APPROVED", "aprobado"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.newStatus").value("APPROVED"))
                .andExpect(jsonPath("$.performedBy").value("qm2"));

        assertThat(capaRepository.findById(capa.getId()).orElseThrow().getStatus()).isEqualTo(CapaStatus.APPROVED);
        assertThat(auditLogRepository.findByEntityTypeAndEntityIdOrderByTimestampAsc(EntityType.CAPA, capa.getId()))
                .hasSize(1);
    }

    @Test
    @WithMockUser(username = "deptowner1", roles = "DEPARTMENT_OWNER")
    void aprobarConRolIncorrectoEsRechazadoPorSpringSecuritySinLlegarAlWorkflow() throws Exception {
        Capa capa = persistCapa("reporter1", CapaStatus.SUBMITTED);

        mockMvc.perform(post("/api/capas/{id}/transitions", capa.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new TransitionRequest("APPROVED", null))))
                .andExpect(status().isForbidden());

        assertThat(capaRepository.findById(capa.getId()).orElseThrow().getStatus()).isEqualTo(CapaStatus.SUBMITTED);
        assertThat(auditLogRepository.findByEntityTypeAndEntityIdOrderByTimestampAsc(EntityType.CAPA, capa.getId()))
                .isEmpty();
    }

    @Test
    @WithMockUser(username = "qm1", roles = "QUALITY_MANAGER")
    void unIntentoDeAutoAprobacionEsRechazadoAunqueElRolSeaCorrecto() throws Exception {
        // qm1 es tanto quien creo/envio la CAPA como quien intenta aprobarla: el rol es
        // correcto (pasa @PreAuthorize) pero la segregacion de funciones lo bloquea dentro
        // del workflow.
        Capa capa = persistCapa("qm1", CapaStatus.SUBMITTED);

        mockMvc.perform(post("/api/capas/{id}/transitions", capa.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new TransitionRequest("APPROVED", null))))
                .andExpect(status().isBadRequest());

        assertThat(capaRepository.findById(capa.getId()).orElseThrow().getStatus()).isEqualTo(CapaStatus.SUBMITTED);
    }

    private Capa persistCapa(String createdBy, CapaStatus initialStatus) {
        NonConformance nc = new NonConformance(UUID.randomUUID().toString(), "Pieza fuera de tolerancia",
                "Diametro fuera de rango", "reporter1", LocalDateTime.now(), Severity.HIGH);
        nonConformanceRepository.save(nc);

        Capa capa = new Capa(UUID.randomUUID().toString(), Set.of(nc), "Causa raiz: calibracion",
                "Recalibrar herramienta", "deptowner1", LocalDate.now().plusDays(14), createdBy, LocalDateTime.now());
        capa.setStatus(initialStatus);
        return capaRepository.save(capa);
    }
}
