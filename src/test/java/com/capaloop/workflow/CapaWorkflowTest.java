package com.capaloop.workflow;

import com.capaloop.domain.AuditEntry;
import com.capaloop.domain.Capa;
import com.capaloop.domain.CapaStatus;
import com.capaloop.domain.EntityType;
import com.capaloop.domain.NonConformance;
import com.capaloop.domain.Role;
import com.capaloop.domain.Severity;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CapaWorkflowTest {

    private final CapaWorkflow workflow = new CapaWorkflow();

    private Capa newCapa(String createdBy) {
        NonConformance nc = new NonConformance(
                "nc-1",
                "Pieza fuera de tolerancia",
                "Diametro fuera de rango en lote 4521",
                "reporter-1",
                LocalDateTime.now(),
                Severity.HIGH
        );
        return new Capa(
                "capa-1",
                Set.of(nc),
                "Causa raiz: falta de calibracion del torque",
                "Recalibrar herramienta y formar al operario",
                "dept-owner-1",
                LocalDate.now().plusDays(14),
                createdBy,
                LocalDateTime.now()
        );
    }

    // ---- Transiciones validas ----

    @Test
    void reporterEnviaUnaCapaEnBorrador() {
        Capa capa = newCapa("reporter-1");

        AuditEntry entry = workflow.transition(capa, CapaStatus.SUBMITTED, "reporter-1", Role.REPORTER, "listo para revision");

        assertThat(capa.getStatus()).isEqualTo(CapaStatus.SUBMITTED);
        assertThat(entry.previousStatus()).isEqualTo("DRAFT");
        assertThat(entry.newStatus()).isEqualTo("SUBMITTED");
    }

    @Test
    void qualityManagerPasaSubmittedAUnderReview() {
        Capa capa = newCapa("reporter-1");
        submit(capa, "reporter-1");

        AuditEntry entry = workflow.transition(capa, CapaStatus.UNDER_REVIEW, "qm-1", Role.QUALITY_MANAGER, null);

        assertThat(capa.getStatus()).isEqualTo(CapaStatus.UNDER_REVIEW);
        assertThat(entry.performedByRole()).isEqualTo(Role.QUALITY_MANAGER);
    }

    @Test
    void qualityManagerApruebaDesdeSubmitted() {
        Capa capa = newCapa("reporter-1");
        submit(capa, "reporter-1");

        workflow.transition(capa, CapaStatus.APPROVED, "qm-1", Role.QUALITY_MANAGER, "aprobado");

        assertThat(capa.getStatus()).isEqualTo(CapaStatus.APPROVED);
    }

    @Test
    void qualityManagerApruebaDesdeUnderReview() {
        Capa capa = newCapa("reporter-1");
        submit(capa, "reporter-1");
        workflow.transition(capa, CapaStatus.UNDER_REVIEW, "qm-1", Role.QUALITY_MANAGER, null);

        workflow.transition(capa, CapaStatus.APPROVED, "qm-1", Role.QUALITY_MANAGER, "aprobado tras revision");

        assertThat(capa.getStatus()).isEqualTo(CapaStatus.APPROVED);
    }

    @Test
    void qualityManagerRechazaDesdeSubmitted() {
        Capa capa = newCapa("reporter-1");
        submit(capa, "reporter-1");

        AuditEntry entry = workflow.transition(capa, CapaStatus.REJECTED, "qm-1", Role.QUALITY_MANAGER, "causa raiz insuficiente");

        assertThat(capa.getStatus()).isEqualTo(CapaStatus.REJECTED);
        assertThat(entry.comment()).isEqualTo("causa raiz insuficiente");
    }

    @Test
    void departmentOwnerInicioProgresoTrasAprobacion() {
        Capa capa = approvedCapa();

        workflow.transition(capa, CapaStatus.IN_PROGRESS, "dept-owner-1", Role.DEPARTMENT_OWNER, null);

        assertThat(capa.getStatus()).isEqualTo(CapaStatus.IN_PROGRESS);
    }

    @Test
    void departmentOwnerPideVerificacion() {
        Capa capa = inProgressCapa();

        AuditEntry entry = workflow.transition(capa, CapaStatus.PENDING_VERIFICATION, "dept-owner-1", Role.DEPARTMENT_OWNER, null);

        assertThat(capa.getStatus()).isEqualTo(CapaStatus.PENDING_VERIFICATION);
        assertThat(entry.entityType()).isEqualTo(EntityType.CAPA);
    }

    @Test
    void auditorVerificaComoCorrecta() {
        Capa capa = pendingVerificationCapa();

        workflow.transition(capa, CapaStatus.VERIFIED, "auditor-1", Role.AUDITOR, "verificado en planta");

        assertThat(capa.getStatus()).isEqualTo(CapaStatus.VERIFIED);
    }

    @Test
    void auditorPideRetrabajo() {
        Capa capa = pendingVerificationCapa();

        AuditEntry entry = workflow.transition(capa, CapaStatus.REWORK_REQUIRED, "auditor-1", Role.AUDITOR, "no elimina la causa raiz");

        assertThat(capa.getStatus()).isEqualTo(CapaStatus.REWORK_REQUIRED);
        assertThat(entry.newStatus()).isEqualTo("REWORK_REQUIRED");
    }

    @Test
    void reworkRequiredVuelveAInProgressNoADraft() {
        Capa capa = pendingVerificationCapa();
        workflow.transition(capa, CapaStatus.REWORK_REQUIRED, "auditor-1", Role.AUDITOR, "insuficiente");

        AuditEntry entry = workflow.transition(capa, CapaStatus.IN_PROGRESS, "dept-owner-1", Role.DEPARTMENT_OWNER, "reintentando");

        assertThat(capa.getStatus()).isEqualTo(CapaStatus.IN_PROGRESS);
        assertThat(entry.previousStatus()).isEqualTo("REWORK_REQUIRED");
        assertThat(entry.newStatus()).isEqualTo("IN_PROGRESS");
    }

    @Test
    void qualityManagerCierraUnaCapaVerificada() {
        Capa capa = pendingVerificationCapa();
        workflow.transition(capa, CapaStatus.VERIFIED, "auditor-1", Role.AUDITOR, null);

        workflow.transition(capa, CapaStatus.CLOSED, "qm-1", Role.QUALITY_MANAGER, "cerrado");

        assertThat(capa.getStatus()).isEqualTo(CapaStatus.CLOSED);
    }

    // ---- Transiciones invalidas: rol incorrecto ----

    @Test
    void departmentOwnerNoPuedeAprobar() {
        Capa capa = newCapa("reporter-1");
        submit(capa, "reporter-1");

        assertThatThrownBy(() -> workflow.transition(capa, CapaStatus.APPROVED, "dept-owner-1", Role.DEPARTMENT_OWNER, null))
                .isInstanceOf(InvalidTransitionException.class);
        assertThat(capa.getStatus()).isEqualTo(CapaStatus.SUBMITTED);
    }

    @Test
    void reporterNoPuedeIniciarProgreso() {
        Capa capa = approvedCapa();

        assertThatThrownBy(() -> workflow.transition(capa, CapaStatus.IN_PROGRESS, "reporter-1", Role.REPORTER, null))
                .isInstanceOf(InvalidTransitionException.class);
    }

    @Test
    void qualityManagerNoPuedePedirVerificacion() {
        Capa capa = inProgressCapa();

        assertThatThrownBy(() -> workflow.transition(capa, CapaStatus.PENDING_VERIFICATION, "qm-1", Role.QUALITY_MANAGER, null))
                .isInstanceOf(InvalidTransitionException.class);
    }

    @Test
    void departmentOwnerNoPuedeVerificar() {
        Capa capa = pendingVerificationCapa();

        assertThatThrownBy(() -> workflow.transition(capa, CapaStatus.VERIFIED, "dept-owner-1", Role.DEPARTMENT_OWNER, null))
                .isInstanceOf(InvalidTransitionException.class);
    }

    @Test
    void auditorNoPuedeAprobarUnaCapaEnRevision() {
        Capa capa = newCapa("reporter-1");
        submit(capa, "reporter-1");

        assertThatThrownBy(() -> workflow.transition(capa, CapaStatus.APPROVED, "auditor-1", Role.AUDITOR, null))
                .isInstanceOf(InvalidTransitionException.class);
    }

    // ---- Transiciones invalidas: no existe la transicion ----

    @Test
    void noSePuedeSaltarDirectamenteDeDraftAAprobado() {
        Capa capa = newCapa("reporter-1");

        assertThatThrownBy(() -> workflow.transition(capa, CapaStatus.APPROVED, "qm-1", Role.QUALITY_MANAGER, null))
                .isInstanceOf(InvalidTransitionException.class);
        assertThat(capa.getStatus()).isEqualTo(CapaStatus.DRAFT);
    }

    @Test
    void reworkRequiredNuncaVuelveADraft() {
        Capa capa = pendingVerificationCapa();
        workflow.transition(capa, CapaStatus.REWORK_REQUIRED, "auditor-1", Role.AUDITOR, null);

        assertThatThrownBy(() -> workflow.transition(capa, CapaStatus.DRAFT, "dept-owner-1", Role.DEPARTMENT_OWNER, null))
                .isInstanceOf(InvalidTransitionException.class);
        assertThat(capa.getStatus()).isEqualTo(CapaStatus.REWORK_REQUIRED);
    }

    @Test
    void unaCapaCerradaNoAceptaMasTransiciones() {
        Capa capa = pendingVerificationCapa();
        workflow.transition(capa, CapaStatus.VERIFIED, "auditor-1", Role.AUDITOR, null);
        workflow.transition(capa, CapaStatus.CLOSED, "qm-1", Role.QUALITY_MANAGER, null);

        assertThatThrownBy(() -> workflow.transition(capa, CapaStatus.IN_PROGRESS, "dept-owner-1", Role.DEPARTMENT_OWNER, null))
                .isInstanceOf(InvalidTransitionException.class);
    }

    // ---- Segregacion de funciones: no auto-aprobacion ----

    @Test
    void elCreadorNoPuedeAprobarSuPropiaCapaAunqueTengaElRolCorrecto() {
        Capa capa = newCapa("misma-persona");
        submit(capa, "misma-persona");

        assertThatThrownBy(() -> workflow.transition(capa, CapaStatus.APPROVED, "misma-persona", Role.QUALITY_MANAGER, null))
                .isInstanceOf(SelfApprovalNotAllowedException.class);
        assertThat(capa.getStatus()).isEqualTo(CapaStatus.SUBMITTED);
    }

    @Test
    void elCreadorNoPuedeRechazarSuPropiaCapa() {
        Capa capa = newCapa("misma-persona");
        submit(capa, "misma-persona");

        assertThatThrownBy(() -> workflow.transition(capa, CapaStatus.REJECTED, "misma-persona", Role.QUALITY_MANAGER, null))
                .isInstanceOf(SelfApprovalNotAllowedException.class);
    }

    @Test
    void otroQualityManagerSiPuedeAprobarLaCapaDeOtraPersona() {
        Capa capa = newCapa("reporter-1");
        submit(capa, "reporter-1");

        AuditEntry entry = workflow.transition(capa, CapaStatus.APPROVED, "qm-2", Role.QUALITY_MANAGER, null);

        assertThat(capa.getStatus()).isEqualTo(CapaStatus.APPROVED);
        assertThat(entry.performedBy()).isEqualTo("qm-2");
    }

    // ---- Contenido del AuditEntry ----

    @Test
    void laTransicionGeneraExactamenteUnAuditEntryConLosDatosCorrectos() {
        Capa capa = newCapa("reporter-1");

        AuditEntry entry = workflow.transition(capa, CapaStatus.SUBMITTED, "reporter-1", Role.REPORTER, "enviado a revision");

        assertThat(entry.id()).isNotBlank();
        assertThat(entry.entityType()).isEqualTo(EntityType.CAPA);
        assertThat(entry.entityId()).isEqualTo("capa-1");
        assertThat(entry.previousStatus()).isEqualTo("DRAFT");
        assertThat(entry.newStatus()).isEqualTo("SUBMITTED");
        assertThat(entry.performedBy()).isEqualTo("reporter-1");
        assertThat(entry.performedByRole()).isEqualTo(Role.REPORTER);
        assertThat(entry.timestamp()).isNotNull();
        assertThat(entry.comment()).isEqualTo("enviado a revision");
    }

    @Test
    void elComentarioEsOpcional() {
        Capa capa = newCapa("reporter-1");

        AuditEntry entry = workflow.transition(capa, CapaStatus.SUBMITTED, "reporter-1", Role.REPORTER, null);

        assertThat(entry.comment()).isNull();
    }

    // ---- helpers ----

    private void submit(Capa capa, String reporterId) {
        workflow.transition(capa, CapaStatus.SUBMITTED, reporterId, Role.REPORTER, null);
    }

    private Capa approvedCapa() {
        Capa capa = newCapa("reporter-1");
        submit(capa, "reporter-1");
        workflow.transition(capa, CapaStatus.APPROVED, "qm-1", Role.QUALITY_MANAGER, null);
        return capa;
    }

    private Capa inProgressCapa() {
        Capa capa = approvedCapa();
        workflow.transition(capa, CapaStatus.IN_PROGRESS, "dept-owner-1", Role.DEPARTMENT_OWNER, null);
        return capa;
    }

    private Capa pendingVerificationCapa() {
        Capa capa = inProgressCapa();
        workflow.transition(capa, CapaStatus.PENDING_VERIFICATION, "dept-owner-1", Role.DEPARTMENT_OWNER, null);
        return capa;
    }
}
