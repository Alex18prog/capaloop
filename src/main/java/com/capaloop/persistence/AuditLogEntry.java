package com.capaloop.persistence;

import com.capaloop.domain.AuditEntry;
import com.capaloop.domain.EntityType;
import com.capaloop.domain.Role;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * Espejo persistible del {@link AuditEntry} inmutable que devuelven
 * NonConformanceWorkflow/CapaWorkflow (Fase 1). Se mantiene deliberadamente
 * separado del record de dominio: el record de la maquina de estados no se
 * toca (sigue tal cual la Fase 1 lo definio y sus tests lo esperan), y esta
 * clase es solo el detalle de infraestructura que le da persistencia.
 */
@Entity
@Table(name = "audit_log")
public class AuditLogEntry {

    @Id
    private String id;

    @Enumerated(EnumType.STRING)
    private EntityType entityType;

    private String entityId;

    private String previousStatus;

    private String newStatus;

    private String performedBy;

    @Enumerated(EnumType.STRING)
    private Role performedByRole;

    private Instant timestamp;

    private String comment;

    protected AuditLogEntry() {
        // requerido por JPA
    }

    private AuditLogEntry(String id, EntityType entityType, String entityId, String previousStatus,
                           String newStatus, String performedBy, Role performedByRole, Instant timestamp,
                           String comment) {
        this.id = id;
        this.entityType = entityType;
        this.entityId = entityId;
        this.previousStatus = previousStatus;
        this.newStatus = newStatus;
        this.performedBy = performedBy;
        this.performedByRole = performedByRole;
        this.timestamp = timestamp;
        this.comment = comment;
    }

    public static AuditLogEntry from(AuditEntry entry) {
        return new AuditLogEntry(entry.id(), entry.entityType(), entry.entityId(), entry.previousStatus(),
                entry.newStatus(), entry.performedBy(), entry.performedByRole(), entry.timestamp(), entry.comment());
    }

    public String getId() {
        return id;
    }

    public EntityType getEntityType() {
        return entityType;
    }

    public String getEntityId() {
        return entityId;
    }

    public String getPreviousStatus() {
        return previousStatus;
    }

    public String getNewStatus() {
        return newStatus;
    }

    public String getPerformedBy() {
        return performedBy;
    }

    public Role getPerformedByRole() {
        return performedByRole;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public String getComment() {
        return comment;
    }
}
