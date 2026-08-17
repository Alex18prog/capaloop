package com.capaloop.workflow;

import com.capaloop.domain.AuditEntry;
import com.capaloop.domain.EntityType;
import com.capaloop.domain.NonConformance;
import com.capaloop.domain.NonConformanceStatus;
import com.capaloop.domain.Role;
import com.capaloop.domain.Severity;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class NonConformanceWorkflowTest {

    private final NonConformanceWorkflow workflow = new NonConformanceWorkflow();

    private NonConformance newNc(String reportedBy) {
        return new NonConformance(
                "nc-1",
                "Pieza fuera de tolerancia",
                "Diametro fuera de rango en lote 4521",
                reportedBy,
                LocalDateTime.now(),
                Severity.HIGH
        );
    }

    @Test
    void reporterEnviaUnaNcEnBorrador() {
        NonConformance nc = newNc("reporter-1");

        AuditEntry entry = workflow.transition(nc, NonConformanceStatus.SUBMITTED, "reporter-1", Role.REPORTER, null);

        assertThat(nc.getStatus()).isEqualTo(NonConformanceStatus.SUBMITTED);
        assertThat(entry.entityType()).isEqualTo(EntityType.NON_CONFORMANCE);
    }

    @Test
    void qualityManagerApruebaTrasRevision() {
        NonConformance nc = newNc("reporter-1");
        workflow.transition(nc, NonConformanceStatus.SUBMITTED, "reporter-1", Role.REPORTER, null);
        workflow.transition(nc, NonConformanceStatus.UNDER_REVIEW, "qm-1", Role.QUALITY_MANAGER, null);

        workflow.transition(nc, NonConformanceStatus.APPROVED, "qm-1", Role.QUALITY_MANAGER, "confirmado en planta");

        assertThat(nc.getStatus()).isEqualTo(NonConformanceStatus.APPROVED);
    }

    @Test
    void qualityManagerRechazaYLuegoSePuedeCerrar() {
        NonConformance nc = newNc("reporter-1");
        workflow.transition(nc, NonConformanceStatus.SUBMITTED, "reporter-1", Role.REPORTER, null);
        workflow.transition(nc, NonConformanceStatus.REJECTED, "qm-1", Role.QUALITY_MANAGER, "duplicado de nc-990");

        AuditEntry entry = workflow.transition(nc, NonConformanceStatus.CLOSED, "qm-1", Role.QUALITY_MANAGER, null);

        assertThat(nc.getStatus()).isEqualTo(NonConformanceStatus.CLOSED);
        assertThat(entry.previousStatus()).isEqualTo("REJECTED");
    }

    @Test
    void reporterNoPuedeAprobarNiSiendoQualityManagerEnOtroContexto() {
        NonConformance nc = newNc("misma-persona");
        workflow.transition(nc, NonConformanceStatus.SUBMITTED, "misma-persona", Role.REPORTER, null);

        assertThatThrownBy(() ->
                workflow.transition(nc, NonConformanceStatus.APPROVED, "misma-persona", Role.QUALITY_MANAGER, null))
                .isInstanceOf(SelfApprovalNotAllowedException.class);
        assertThat(nc.getStatus()).isEqualTo(NonConformanceStatus.SUBMITTED);
    }

    @Test
    void unRolNoAutorizadoNoPuedeEnviarLaNc() {
        NonConformance nc = newNc("reporter-1");

        assertThatThrownBy(() ->
                workflow.transition(nc, NonConformanceStatus.SUBMITTED, "auditor-1", Role.AUDITOR, null))
                .isInstanceOf(InvalidTransitionException.class);
        assertThat(nc.getStatus()).isEqualTo(NonConformanceStatus.DRAFT);
    }

    @Test
    void unaNcNoEjecutaElCicloDeCapaDirectamente() {
        NonConformance nc = newNc("reporter-1");
        workflow.transition(nc, NonConformanceStatus.SUBMITTED, "reporter-1", Role.REPORTER, null);
        workflow.transition(nc, NonConformanceStatus.APPROVED, "qm-1", Role.QUALITY_MANAGER, null);

        assertThatThrownBy(() ->
                workflow.transition(nc, NonConformanceStatus.IN_PROGRESS, "dept-owner-1", Role.DEPARTMENT_OWNER, null))
                .isInstanceOf(InvalidTransitionException.class);
    }
}
