package com.capaloop.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Describe un problema encontrado en produccion. Su estado solo debe
 * cambiar a traves de {@link com.capaloop.workflow.NonConformanceWorkflow},
 * que es quien valida la transicion y produce el {@link AuditEntry}
 * correspondiente. Esta clase (Fase 2) es una entidad JPA de persistencia
 * pura: no conoce ni valida ninguna regla de transicion.
 */
@Entity
@Table(name = "non_conformances")
public class NonConformance {

    @Id
    private String id;

    private String title;

    private String description;

    private String reportedBy;

    private LocalDateTime reportedAt;

    @Enumerated(EnumType.STRING)
    private Severity severity;

    @Enumerated(EnumType.STRING)
    private NonConformanceStatus status;

    protected NonConformance() {
        // requerido por JPA
    }

    public NonConformance(String id, String title, String description, String reportedBy,
                           LocalDateTime reportedAt, Severity severity) {
        this.id = Objects.requireNonNull(id, "id");
        this.title = Objects.requireNonNull(title, "title");
        this.description = Objects.requireNonNull(description, "description");
        this.reportedBy = Objects.requireNonNull(reportedBy, "reportedBy");
        this.reportedAt = Objects.requireNonNull(reportedAt, "reportedAt");
        this.severity = Objects.requireNonNull(severity, "severity");
        this.status = NonConformanceStatus.DRAFT;
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public String getReportedBy() {
        return reportedBy;
    }

    public LocalDateTime getReportedAt() {
        return reportedAt;
    }

    public Severity getSeverity() {
        return severity;
    }

    public NonConformanceStatus getStatus() {
        return status;
    }

    /**
     * Solo debe invocarse desde {@link com.capaloop.workflow.NonConformanceWorkflow}
     * tras validar la transicion. No usar directamente para saltarse el motor de estados.
     */
    public void setStatus(NonConformanceStatus status) {
        this.status = Objects.requireNonNull(status, "status");
    }
}
