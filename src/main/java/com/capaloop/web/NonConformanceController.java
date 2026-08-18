package com.capaloop.web;

import com.capaloop.domain.AuditEntry;
import com.capaloop.domain.EntityType;
import com.capaloop.domain.NonConformanceStatus;
import com.capaloop.domain.Role;
import com.capaloop.dto.AuditEntryResponse;
import com.capaloop.dto.NonConformanceCreateRequest;
import com.capaloop.dto.NonConformanceResponse;
import com.capaloop.dto.TransitionRequest;
import com.capaloop.security.SecurityRoles;
import com.capaloop.service.AuditLogService;
import com.capaloop.service.NonConformanceService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/nonconformances")
public class NonConformanceController {

    private final NonConformanceService service;
    private final AuditLogService auditLogService;

    public NonConformanceController(NonConformanceService service, AuditLogService auditLogService) {
        this.service = service;
        this.auditLogService = auditLogService;
    }

    @PostMapping
    public ResponseEntity<NonConformanceResponse> create(@Valid @RequestBody NonConformanceCreateRequest request,
                                                           Authentication authentication) {
        NonConformanceResponse created = service.create(request, authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    public List<NonConformanceResponse> list() {
        return service.list();
    }

    @GetMapping("/{id}")
    public NonConformanceResponse get(@PathVariable String id) {
        return service.get(id);
    }

    @PreAuthorize("@nonConformanceTransitionGuard.canTransition(#id, #request.targetStatus(), authentication)")
    @PostMapping("/{id}/transitions")
    public AuditEntryResponse transition(@PathVariable String id, @Valid @RequestBody TransitionRequest request,
                                          Authentication authentication) {
        NonConformanceStatus target = parseStatus(request.targetStatus());
        Role role = SecurityRoles.singleRoleOf(authentication);
        AuditEntry entry = service.transition(id, target, authentication.getName(), role, request.comment());
        return AuditEntryResponse.from(entry);
    }

    @GetMapping("/{id}/audit-log")
    public List<AuditEntryResponse> auditLog(@PathVariable String id) {
        return auditLogService.historyFor(EntityType.NON_CONFORMANCE, id);
    }

    private NonConformanceStatus parseStatus(String raw) {
        try {
            return NonConformanceStatus.valueOf(raw);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Estado destino invalido para NonConformance: " + raw);
        }
    }
}
