package com.capaloop.security;

import com.capaloop.domain.Role;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;

/**
 * Extrae el rol de CapaLoop bajo el que actua el usuario autenticado.
 * Deliberadamente devuelve UN solo Role, nunca un conjunto: cada request
 * se atiende bajo un unico rol explicito, nunca "cualquiera de los que
 * tenga el usuario" (ver la regla de segregacion de funciones de la
 * Fase 1). En este sistema cada cuenta tiene exactamente un rol.
 */
public final class SecurityRoles {

    private SecurityRoles() {
    }

    public static Role singleRoleOf(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(authority -> authority.startsWith("ROLE_"))
                .map(authority -> authority.substring("ROLE_".length()))
                .map(Role::valueOf)
                .findFirst()
                .orElseThrow(() -> new AccessDeniedException(
                        "El usuario autenticado no tiene ningun rol de CapaLoop asignado"));
    }
}
