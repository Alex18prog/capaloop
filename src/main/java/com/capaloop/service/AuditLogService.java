package com.capaloop.service;

import com.capaloop.domain.AuditEntry;
import com.capaloop.domain.EntityType;
import com.capaloop.dto.AuditEntryResponse;
import com.capaloop.persistence.AuditLogEntry;
import com.capaloop.persistence.AuditLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AuditLogService {

    private final AuditLogRepository repository;

    public AuditLogService(AuditLogRepository repository) {
        this.repository = repository;
    }

    /** Persiste el AuditEntry inmutable que devuelve un workflow tras una transicion valida. */
    @Transactional
    public void record(AuditEntry entry) {
        repository.save(AuditLogEntry.from(entry));
    }

    @Transactional(readOnly = true)
    public List<AuditEntryResponse> historyFor(EntityType entityType, String entityId) {
        return repository.findByEntityTypeAndEntityIdOrderByTimestampAsc(entityType, entityId)
                .stream()
                .map(AuditEntryResponse::from)
                .toList();
    }
}
