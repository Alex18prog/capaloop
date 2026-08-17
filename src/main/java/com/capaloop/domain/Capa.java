package com.capaloop.domain;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * Accion correctiva/preventiva ligada a una o mas NonConformance. Su
 * estado solo debe cambiar a traves de {@link com.capaloop.workflow.CapaWorkflow},
 * que es quien valida la transicion y produce el {@link AuditEntry}
 * correspondiente.
 */
public class Capa {

    private final String id;
    private final List<String> nonConformanceIds;
    private final String rootCauseAnalysis;
    private final String proposedAction;
    private final String assignedTo;
    private final LocalDate dueDate;
    private final String createdBy;
    private final LocalDateTime createdAt;
    private CapaStatus status;

    public Capa(String id, List<String> nonConformanceIds, String rootCauseAnalysis, String proposedAction,
                String assignedTo, LocalDate dueDate, String createdBy, LocalDateTime createdAt) {
        this.id = Objects.requireNonNull(id, "id");
        this.nonConformanceIds = List.copyOf(Objects.requireNonNull(nonConformanceIds, "nonConformanceIds"));
        if (this.nonConformanceIds.isEmpty()) {
            throw new IllegalArgumentException("Una CAPA debe estar ligada a al menos una NonConformance");
        }
        this.rootCauseAnalysis = Objects.requireNonNull(rootCauseAnalysis, "rootCauseAnalysis");
        this.proposedAction = Objects.requireNonNull(proposedAction, "proposedAction");
        this.assignedTo = Objects.requireNonNull(assignedTo, "assignedTo");
        this.dueDate = Objects.requireNonNull(dueDate, "dueDate");
        this.createdBy = Objects.requireNonNull(createdBy, "createdBy");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
        this.status = CapaStatus.DRAFT;
    }

    public String getId() {
        return id;
    }

    public List<String> getNonConformanceIds() {
        return nonConformanceIds;
    }

    public String getRootCauseAnalysis() {
        return rootCauseAnalysis;
    }

    public String getProposedAction() {
        return proposedAction;
    }

    public String getAssignedTo() {
        return assignedTo;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    /** Quien creo (y por tanto envio) la CAPA. Usado para impedir la auto-aprobacion. */
    public String getCreatedBy() {
        return createdBy;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public CapaStatus getStatus() {
        return status;
    }

    /**
     * Solo debe invocarse desde {@link com.capaloop.workflow.CapaWorkflow}
     * tras validar la transicion. No usar directamente para saltarse el motor de estados.
     */
    public void setStatus(CapaStatus status) {
        this.status = Objects.requireNonNull(status, "status");
    }
}
