package com.capaloop.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Registro inmutable de una transicion de estado. Se genera exclusivamente
 * dentro de un workflow (nunca a mano) junto con la transicion misma: no
 * puede existir un cambio de estado sin su AuditEntry correspondiente.
 */
public record AuditEntry(
        String id,
        EntityType entityType,
        String entityId,
        String previousStatus,
        String newStatus,
        String performedBy,
        Role performedByRole,
        Instant timestamp,
        String comment
) {
    public AuditEntry {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(entityType, "entityType");
        Objects.requireNonNull(entityId, "entityId");
        Objects.requireNonNull(previousStatus, "previousStatus");
        Objects.requireNonNull(newStatus, "newStatus");
        Objects.requireNonNull(performedBy, "performedBy");
        Objects.requireNonNull(performedByRole, "performedByRole");
        Objects.requireNonNull(timestamp, "timestamp");
        // comment es opcional: puede ser null
    }

    public static AuditEntry of(EntityType entityType, String entityId, String previousStatus,
                                 String newStatus, String performedBy, Role performedByRole, String comment) {
        return new AuditEntry(UUID.randomUUID().toString(), entityType, entityId, previousStatus,
                newStatus, performedBy, performedByRole, Instant.now(), comment);
    }
}
