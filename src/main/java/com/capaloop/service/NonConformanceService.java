package com.capaloop.service;

import com.capaloop.domain.AuditEntry;
import com.capaloop.domain.Capa;
import com.capaloop.domain.CapaStatus;
import com.capaloop.domain.NonConformance;
import com.capaloop.domain.NonConformanceStatus;
import com.capaloop.domain.Role;
import com.capaloop.dto.NonConformanceCreateRequest;
import com.capaloop.dto.NonConformanceResponse;
import com.capaloop.persistence.CapaRepository;
import com.capaloop.persistence.NonConformanceRepository;
import com.capaloop.workflow.NonConformanceWorkflow;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class NonConformanceService {

    private final NonConformanceRepository repository;
    private final CapaRepository capaRepository;
    private final NonConformanceWorkflow workflow;
    private final AuditLogService auditLogService;

    public NonConformanceService(NonConformanceRepository repository, CapaRepository capaRepository,
                                  NonConformanceWorkflow workflow, AuditLogService auditLogService) {
        this.repository = repository;
        this.capaRepository = capaRepository;
        this.workflow = workflow;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public NonConformanceResponse create(NonConformanceCreateRequest request, String reportedBy) {
        NonConformance nc = new NonConformance(UUID.randomUUID().toString(), request.title(), request.description(),
                reportedBy, LocalDateTime.now(), request.severity());
        repository.save(nc);
        return NonConformanceResponse.from(nc);
    }

    @Transactional(readOnly = true)
    public List<NonConformanceResponse> list() {
        return repository.findAll().stream().map(NonConformanceResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public NonConformanceResponse get(String id) {
        return NonConformanceResponse.from(findEntity(id));
    }

    @Transactional
    public AuditEntry transition(String id, NonConformanceStatus target, String actorId, Role actorRole, String comment) {
        NonConformance nc = findEntity(id);

        // Ver NonConformanceAutoCloseService: red de seguridad para el cierre manual.
        if (target == NonConformanceStatus.CLOSED && nc.getStatus() == NonConformanceStatus.APPROVED) {
            List<String> pending = capaRepository.findByNonConformances_Id(id).stream()
                    .filter(c -> c.getStatus() != CapaStatus.VERIFIED && c.getStatus() != CapaStatus.CLOSED)
                    .map(Capa::getId)
                    .toList();
            if (!pending.isEmpty()) {
                throw new PendingCorrectiveActionException(
                        "No se puede cerrar la NonConformance " + id
                                + ": todavia hay CAPA sin VERIFIED/CLOSED: " + pending);
            }
        }

        AuditEntry entry = workflow.transition(nc, target, actorId, actorRole, comment);
        repository.save(nc);
        auditLogService.record(entry);
        return entry;
    }

    private NonConformance findEntity(String id) {
        return repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("NonConformance no encontrada: " + id));
    }
}
