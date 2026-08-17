package com.capaloop.security;

import com.capaloop.domain.Capa;
import com.capaloop.domain.CapaStatus;
import com.capaloop.domain.Role;
import com.capaloop.persistence.CapaRepository;
import com.capaloop.workflow.CapaWorkflow;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

/**
 * Primera de las dos comprobaciones de rol (defensa en profundidad, ver
 * SecurityConfig): esta se evalua en @PreAuthorize, ANTES de que el
 * controlador -y por tanto CapaWorkflow.transition- se ejecuten siquiera.
 * Usa CapaWorkflow.isTransitionAllowed(...) -la misma tabla de reglas que
 * usa la transicion real- para no mantener una copia manual que se
 * pudiera desincronizar. La segunda comprobacion (y la de segregacion de
 * funciones) vive dentro de CapaWorkflow.transition y se ejecuta siempre,
 * la llame quien la llame.
 */
@Component("capaTransitionGuard")
public class CapaTransitionGuard {

    private final CapaRepository capaRepository;
    private final CapaWorkflow capaWorkflow;

    public CapaTransitionGuard(CapaRepository capaRepository, CapaWorkflow capaWorkflow) {
        this.capaRepository = capaRepository;
        this.capaWorkflow = capaWorkflow;
    }

    public boolean canTransition(String capaId, String targetStatus, Authentication authentication) {
        Capa capa = capaRepository.findById(capaId).orElse(null);
        if (capa == null) {
            return true; // que el controlador devuelva 404, no que la seguridad lo enmascare con un 403
        }

        CapaStatus target;
        try {
            target = CapaStatus.valueOf(targetStatus);
        } catch (IllegalArgumentException e) {
            return true; // estado destino invalido: que lo rechace el controlador con 400
        }

        Role role;
        try {
            role = SecurityRoles.singleRoleOf(authentication);
        } catch (AccessDeniedException e) {
            return false;
        }

        return capaWorkflow.isTransitionAllowed(capa.getStatus(), target, role);
    }
}
