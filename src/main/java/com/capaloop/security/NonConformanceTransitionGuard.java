package com.capaloop.security;

import com.capaloop.domain.NonConformance;
import com.capaloop.domain.NonConformanceStatus;
import com.capaloop.domain.Role;
import com.capaloop.persistence.NonConformanceRepository;
import com.capaloop.workflow.NonConformanceWorkflow;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

/**
 * Ver CapaTransitionGuard: mismo patron para NonConformance. La regla
 * adicional de la Fase 2 (no cerrar una NC en APPROVED con CAPA sin
 * verificar) NO se comprueba aqui -eso depende de datos de otras
 * entidades y vive en NonConformanceService- este guard solo replica,
 * como primera barrera, el permiso por rol que ya define
 * NonConformanceWorkflow.
 */
@Component("nonConformanceTransitionGuard")
public class NonConformanceTransitionGuard {

    private final NonConformanceRepository nonConformanceRepository;
    private final NonConformanceWorkflow workflow;

    public NonConformanceTransitionGuard(NonConformanceRepository nonConformanceRepository,
                                          NonConformanceWorkflow workflow) {
        this.nonConformanceRepository = nonConformanceRepository;
        this.workflow = workflow;
    }

    public boolean canTransition(String nonConformanceId, String targetStatus, Authentication authentication) {
        NonConformance nc = nonConformanceRepository.findById(nonConformanceId).orElse(null);
        if (nc == null) {
            return true;
        }

        NonConformanceStatus target;
        try {
            target = NonConformanceStatus.valueOf(targetStatus);
        } catch (IllegalArgumentException e) {
            return true;
        }

        Role role;
        try {
            role = SecurityRoles.singleRoleOf(authentication);
        } catch (AccessDeniedException e) {
            return false;
        }

        return workflow.isTransitionAllowed(nc.getStatus(), target, role);
    }
}
