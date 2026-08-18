package com.capaloop.web;

import com.capaloop.domain.AuditEntry;
import com.capaloop.domain.CapaStatus;
import com.capaloop.domain.EntityType;
import com.capaloop.domain.Role;
import com.capaloop.dto.AuditEntryResponse;
import com.capaloop.dto.CapaCreateRequest;
import com.capaloop.dto.CapaResponse;
import com.capaloop.dto.TransitionRequest;
import com.capaloop.security.SecurityRoles;
import com.capaloop.service.AuditLogService;
import com.capaloop.service.CapaService;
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
@RequestMapping("/api/capas")
public class CapaController {

    private final CapaService service;
    private final AuditLogService auditLogService;

    public CapaController(CapaService service, AuditLogService auditLogService) {
        this.service = service;
        this.auditLogService = auditLogService;
    }

    @PostMapping
    public ResponseEntity<CapaResponse> create(@Valid @RequestBody CapaCreateRequest request, Authentication authentication) {
        CapaResponse created = service.create(request, authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    public List<CapaResponse> list() {
        return service.list();
    }

    @GetMapping("/{id}")
    public CapaResponse get(@PathVariable String id) {
        return service.get(id);
    }

    @PreAuthorize("@capaTransitionGuard.canTransition(#id, #request.targetStatus(), authentication)")
    @PostMapping("/{id}/transitions")
    public AuditEntryResponse transition(@PathVariable String id, @Valid @RequestBody TransitionRequest request,
                                          Authentication authentication) {
        CapaStatus target = parseStatus(request.targetStatus());
        Role role = SecurityRoles.singleRoleOf(authentication);
        AuditEntry entry = service.transition(id, target, authentication.getName(), role, request.comment());
        return AuditEntryResponse.from(entry);
    }

    @GetMapping("/{id}/audit-log")
    public List<AuditEntryResponse> auditLog(@PathVariable String id) {
        return auditLogService.historyFor(EntityType.CAPA, id);
    }

    private CapaStatus parseStatus(String raw) {
        try {
            return CapaStatus.valueOf(raw);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Estado destino invalido para CAPA: " + raw);
        }
    }
}
