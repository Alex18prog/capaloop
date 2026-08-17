package com.capaloop.dto;

import com.capaloop.domain.AuditEntry;
import com.capaloop.persistence.AuditLogEntry;

import java.time.Instant;

/**
 * Forma "plana" pensada para que el frontend la pinte directamente como
 * linea de tiempo: un item por transicion, ya ordenado cronologicamente
 * por quien la construye (ver AuditLogService), sin que el cliente tenga
 * que re-ordenar ni cruzar datos.
 */
public record AuditEntryResponse(
        String id,
        String entityType,
        String entityId,
        String previousStatus,
        String newStatus,
        String performedBy,
        String performedByRole,
        Instant timestamp,
        String comment
) {
    public static AuditEntryResponse from(AuditEntry entry) {
        return new AuditEntryResponse(entry.id(), entry.entityType().name(), entry.entityId(),
                entry.previousStatus(), entry.newStatus(), entry.performedBy(), entry.performedByRole().name(),
                entry.timestamp(), entry.comment());
    }

    public static AuditEntryResponse from(AuditLogEntry entry) {
        return new AuditEntryResponse(entry.getId(), entry.getEntityType().name(), entry.getEntityId(),
                entry.getPreviousStatus(), entry.getNewStatus(), entry.getPerformedBy(),
                entry.getPerformedByRole().name(), entry.getTimestamp(), entry.getComment());
    }
}
