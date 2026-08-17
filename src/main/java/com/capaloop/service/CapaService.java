package com.capaloop.service;

import com.capaloop.domain.AuditEntry;
import com.capaloop.domain.Capa;
import com.capaloop.domain.CapaStatus;
import com.capaloop.domain.NonConformance;
import com.capaloop.domain.Role;
import com.capaloop.dto.CapaCreateRequest;
import com.capaloop.dto.CapaResponse;
import com.capaloop.persistence.CapaRepository;
import com.capaloop.persistence.NonConformanceRepository;
import com.capaloop.workflow.CapaWorkflow;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class CapaService {

    private final CapaRepository repository;
    private final NonConformanceRepository nonConformanceRepository;
    private final CapaWorkflow workflow;
    private final AuditLogService auditLogService;
    private final NonConformanceAutoCloseService autoCloseService;

    public CapaService(CapaRepository repository, NonConformanceRepository nonConformanceRepository,
                        CapaWorkflow workflow, AuditLogService auditLogService,
                        NonConformanceAutoCloseService autoCloseService) {
        this.repository = repository;
        this.nonConformanceRepository = nonConformanceRepository;
        this.workflow = workflow;
        this.auditLogService = auditLogService;
        this.autoCloseService = autoCloseService;
    }

    @Transactional
    public CapaResponse create(CapaCreateRequest request, String createdBy) {
        Set<NonConformance> nonConformances = request.nonConformanceIds().stream()
                .map(ncId -> nonConformanceRepository.findById(ncId)
                        .orElseThrow(() -> new EntityNotFoundException("NonConformance no encontrada: " + ncId)))
                .collect(Collectors.toSet());

        Capa capa = new Capa(UUID.randomUUID().toString(), nonConformances, request.rootCauseAnalysis(),
                request.proposedAction(), request.assignedTo(), request.dueDate(), createdBy, LocalDateTime.now());
        repository.save(capa);
        return CapaResponse.from(capa);
    }

    @Transactional(readOnly = true)
    public List<CapaResponse> list() {
        return repository.findAll().stream().map(CapaResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public CapaResponse get(String id) {
        return CapaResponse.from(findEntity(id));
    }

    @Transactional
    public AuditEntry transition(String id, CapaStatus target, String actorId, Role actorRole, String comment) {
        Capa capa = findEntity(id);

        AuditEntry entry = workflow.transition(capa, target, actorId, actorRole, comment);
        repository.save(capa);
        auditLogService.record(entry);

        if (target == CapaStatus.VERIFIED || target == CapaStatus.CLOSED) {
            autoCloseService.tryAutoCloseLinkedNonConformances(capa);
        }

        return entry;
    }

    private Capa findEntity(String id) {
        return repository.findById(id).orElseThrow(() -> new EntityNotFoundException("CAPA no encontrada: " + id));
    }
}
