package com.capaloop.domain;

/**
 * Estados posibles de una NonConformance. Comparte el mismo conjunto de
 * constantes que {@link CapaStatus} por consistencia del modelo y del
 * registro de auditoria, aunque el ciclo de vida real de una NC (ver
 * {@link com.capaloop.workflow.NonConformanceWorkflow}) solo recorre un
 * subconjunto: la ejecucion (IN_PROGRESS, PENDING_VERIFICATION, VERIFIED,
 * REWORK_REQUIRED) es responsabilidad de la CAPA asociada.
 */
public enum NonConformanceStatus {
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
