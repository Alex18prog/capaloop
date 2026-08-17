package com.capaloop.domain;

/**
 * Estados posibles de una Capa (accion correctiva/preventiva). Es el
 * ciclo de vida completo: revision y aprobacion, ejecucion, verificacion
 * y cierre. Ver {@link com.capaloop.workflow.CapaWorkflow} para las
 * transiciones validas y quien puede realizarlas.
 */
public enum CapaStatus {
    DRAFT,
    SUBMITTED,
    UNDER_REVIEW,
    APPROVED,
    REJECTED,
    IN_PROGRESS,
    PENDING_VERIFICATION,
    VERIFIED,
    REWORK_REQUIRED,
    CLOSED
}
