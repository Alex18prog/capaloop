package com.capaloop.persistence;

import com.capaloop.domain.EntityType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuditLogRepository extends JpaRepository<AuditLogEntry, String> {

    /** Historial de una entidad, mas antiguo primero (para pintar una linea de tiempo). */
    List<AuditLogEntry> findByEntityTypeAndEntityIdOrderByTimestampAsc(EntityType entityType, String entityId);
}
