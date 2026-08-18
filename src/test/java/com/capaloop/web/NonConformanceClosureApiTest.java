package com.capaloop.web;

import com.capaloop.domain.Capa;
import com.capaloop.domain.CapaStatus;
import com.capaloop.domain.EntityType;
import com.capaloop.domain.NonConformance;
import com.capaloop.domain.NonConformanceStatus;
import com.capaloop.domain.Severity;
import com.capaloop.dto.TransitionRequest;
import com.capaloop.persistence.AuditLogEntry;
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
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Cubre la decision de diseno documentada en NonConformanceAutoCloseService:
 * una NC APPROVED no se cierra sola porque si, y no se puede forzar su
 * cierre manual mientras quede alguna CAPA vinculada sin VERIFIED/CLOSED.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class NonConformanceClosureApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private NonConformanceRepository nonConformanceRepository;

    @Autowired
    private CapaRepository capaRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Test
    @WithMockUser(username = "qm1", roles = "QUALITY_MANAGER")
    void noSePuedeCerrarManualmenteUnaNcConUnaCapaTodaviaSinVerificar() throws Exception {
        NonConformance nc = persistNc(NonConformanceStatus.APPROVED);
        persistCapa(Set.of(nc), CapaStatus.VERIFIED);
        persistCapa(Set.of(nc), CapaStatus.IN_PROGRESS); // esta sigue pendiente

        mockMvc.perform(post("/api/nonconformances/{id}/transitions", nc.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new TransitionRequest("CLOSED", null))))
                .andExpect(status().isBadRequest());

        assertThat(nonConformanceRepository.findById(nc.getId()).orElseThrow().getStatus())
                .isEqualTo(NonConformanceStatus.APPROVED);
    }

    @Test
    @WithMockUser(username = "qm1", roles = "QUALITY_MANAGER")
    void noSePuedeCerrarUnaNcApprovedSinNingunaCapaVinculada() throws Exception {
        // Caso limite (Fase 3): APPROVED pero sin ninguna CAPA vinculada -- con cero
        // CAPA, "no hay ninguna sin VERIFIED/CLOSED" seria vacuamente cierto, asi que
        // esto no se puede colar por el mismo hueco que el escenario anterior.
        NonConformance nc = persistNc(NonConformanceStatus.APPROVED);

        mockMvc.perform(post("/api/nonconformances/{id}/transitions", nc.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new TransitionRequest("CLOSED", null))))
                .andExpect(status().isBadRequest());

        assertThat(nonConformanceRepository.findById(nc.getId()).orElseThrow().getStatus())
                .isEqualTo(NonConformanceStatus.APPROVED);
        assertThat(auditLogRepository.findByEntityTypeAndEntityIdOrderByTimestampAsc(EntityType.NON_CONFORMANCE, nc.getId()))
                .isEmpty();
    }

    @Test
    @WithMockUser(username = "auditor1", roles = "AUDITOR")
    void verificarLaUltimaCapaPendienteCierraLaNcAutomaticamente() throws Exception {
        NonConformance nc = persistNc(NonConformanceStatus.APPROVED);
        persistCapa(Set.of(nc), CapaStatus.VERIFIED); // esta ya estaba resuelta
        Capa pendiente = persistCapa(Set.of(nc), CapaStatus.PENDING_VERIFICATION); // falta esta

        mockMvc.perform(post("/api/capas/{id}/transitions", pendiente.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new TransitionRequest("VERIFIED", "ok en planta"))))
                .andExpect(status().isOk());

        NonConformance reloaded = nonConformanceRepository.findById(nc.getId()).orElseThrow();
        assertThat(reloaded.getStatus()).isEqualTo(NonConformanceStatus.CLOSED);

        List<AuditLogEntry> history = auditLogRepository
                .findByEntityTypeAndEntityIdOrderByTimestampAsc(EntityType.NON_CONFORMANCE, nc.getId());
        assertThat(history).hasSize(1);
        assertThat(history.get(0).getPerformedBy()).isEqualTo("system:auto-close");
        assertThat(history.get(0).getNewStatus()).isEqualTo("CLOSED");
    }

    private NonConformance persistNc(NonConformanceStatus initialStatus) {
        NonConformance nc = new NonConformance(UUID.randomUUID().toString(), "Pieza fuera de tolerancia",
                "Diametro fuera de rango", "reporter1", LocalDateTime.now(), Severity.HIGH);
        nc.setStatus(initialStatus);
        return nonConformanceRepository.save(nc);
    }

    private Capa persistCapa(Set<NonConformance> nonConformances, CapaStatus initialStatus) {
        Capa capa = new Capa(UUID.randomUUID().toString(), nonConformances, "Causa raiz: calibracion",
                "Recalibrar herramienta", "deptowner1", LocalDate.now().plusDays(14), "reporter1", LocalDateTime.now());
        capa.setStatus(initialStatus);
        return capaRepository.save(capa);
    }
}
