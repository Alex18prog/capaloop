package com.capaloop.domain;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Describe un problema encontrado en produccion. Su estado solo debe
 * cambiar a traves de {@link com.capaloop.workflow.NonConformanceWorkflow},
 * que es quien valida la transicion y produce el {@link AuditEntry}
 * correspondiente.
 */
public class NonConformance {

    private final String id;
    private final String title;
    private final String description;
    private final String reportedBy;
    private final LocalDateTime reportedAt;
    private final Severity severity;
    private NonConformanceStatus status;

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
