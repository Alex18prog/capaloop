package com.capaloop.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * Accion correctiva/preventiva ligada a una o mas NonConformance (relacion
 * N:M: una CAPA puede resolver varias NC y una NC puede requerir varias
 * CAPA). Su estado solo debe cambiar a traves de
 * {@link com.capaloop.workflow.CapaWorkflow}, que es quien valida la
 * transicion y produce el {@link AuditEntry} correspondiente. Esta clase
 * (Fase 2) es una entidad JPA de persistencia pura: no conoce ni valida
 * ninguna regla de transicion.
 */
@Entity
@Table(name = "capas")
public class Capa {

    @Id
    private String id;

    @ManyToMany
    @JoinTable(
            name = "capa_nonconformance",
            joinColumns = @JoinColumn(name = "capa_id"),
            inverseJoinColumns = @JoinColumn(name = "nonconformance_id")
    )
    private Set<NonConformance> nonConformances = new HashSet<>();

    private String rootCauseAnalysis;

    private String proposedAction;

    private String assignedTo;

    private LocalDate dueDate;

    private String createdBy;

    private LocalDateTime createdAt;

    @Enumerated(EnumType.STRING)
    private CapaStatus status;

    protected Capa() {
        // requerido por JPA
    }

    public Capa(String id, Set<NonConformance> nonConformances, String rootCauseAnalysis, String proposedAction,
                String assignedTo, LocalDate dueDate, String createdBy, LocalDateTime createdAt) {
        this.id = Objects.requireNonNull(id, "id");
        this.nonConformances = new HashSet<>(Objects.requireNonNull(nonConformances, "nonConformances"));
        if (this.nonConformances.isEmpty()) {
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

    public Set<NonConformance> getNonConformances() {
        return Set.copyOf(nonConformances);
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
