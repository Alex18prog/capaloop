package com.capaloop.workflow;

import com.capaloop.domain.AuditEntry;
import com.capaloop.domain.EntityType;
import com.capaloop.domain.NonConformance;
import com.capaloop.domain.NonConformanceStatus;
import com.capaloop.domain.Role;

import java.util.List;
import java.util.Objects;
import java.util.Set;

import static com.capaloop.domain.NonConformanceStatus.*;
import static com.capaloop.domain.Role.*;

/**
 * Maquina de estados de una NonConformance. Cubre su revision y cierre
 * (DRAFT..CLOSED); la ejecucion de la respuesta (IN_PROGRESS,
 * PENDING_VERIFICATION, VERIFIED, REWORK_REQUIRED) vive en la CAPA
 * asociada y se gestiona con {@link CapaWorkflow}.
 */
public class NonConformanceWorkflow {

    private record TransitionRule(NonConformanceStatus from, NonConformanceStatus to, Set<Role> allowedRoles) {
    }

    private static final List<TransitionRule> RULES = List.of(
            new TransitionRule(DRAFT, SUBMITTED, Set.of(REPORTER)),
            new TransitionRule(SUBMITTED, UNDER_REVIEW, Set.of(QUALITY_MANAGER)),
            new TransitionRule(SUBMITTED, APPROVED, Set.of(QUALITY_MANAGER)),
            new TransitionRule(SUBMITTED, REJECTED, Set.of(QUALITY_MANAGER)),
            new TransitionRule(UNDER_REVIEW, APPROVED, Set.of(QUALITY_MANAGER)),
            new TransitionRule(UNDER_REVIEW, REJECTED, Set.of(QUALITY_MANAGER)),
            new TransitionRule(APPROVED, CLOSED, Set.of(QUALITY_MANAGER)),
            new TransitionRule(REJECTED, CLOSED, Set.of(QUALITY_MANAGER))
    );

    /**
     * Intenta transicionar la NonConformance al estado destino.
     *
     * @param nc        la entidad a transicionar
     * @param target    el estado destino solicitado
     * @param actorId   identificador de quien realiza la accion
     * @param actorRole el UNICO rol bajo el que actua en esta llamada
     * @param comment   comentario opcional (puede ser null)
     * @return el AuditEntry generado por la transicion
     * @throws InvalidTransitionException      si la transicion no existe o el rol no esta autorizado
     * @throws SelfApprovalNotAllowedException si quien aprueba/rechaza es quien reporto la NC
     */
    public AuditEntry transition(NonConformance nc, NonConformanceStatus target, String actorId, Role actorRole, String comment) {
        Objects.requireNonNull(nc, "nc");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(actorId, "actorId");
        Objects.requireNonNull(actorRole, "actorRole");

        NonConformanceStatus current = nc.getStatus();

        TransitionRule rule = RULES.stream()
                .filter(r -> r.from() == current && r.to() == target)
                .findFirst()
                .orElseThrow(() -> new InvalidTransitionException(
                        "No existe una transicion valida de %s a %s para una NonConformance".formatted(current, target)));

        if (!rule.allowedRoles().contains(actorRole)) {
            throw new InvalidTransitionException(
                    "El rol %s no esta autorizado a transicionar una NonConformance de %s a %s (roles permitidos: %s)"
                            .formatted(actorRole, current, target, rule.allowedRoles()));
        }

        if ((target == APPROVED || target == REJECTED) && actorId.equals(nc.getReportedBy())) {
            throw new SelfApprovalNotAllowedException(
                    "El actor '%s' no puede aprobar ni rechazar una NonConformance que el mismo reporto".formatted(actorId));
        }

        nc.setStatus(target);

        return AuditEntry.of(EntityType.NON_CONFORMANCE, nc.getId(), current.name(), target.name(), actorId, actorRole, comment);
    }

    /**
     * Consulta pura (no muta nada) de si un rol podria realizar una transicion
     * dada. Pensada para la capa de seguridad (Fase 2): permite comprobar
     * permisos en Spring Security reutilizando la MISMA tabla de reglas que
     * {@link #transition}, en vez de mantener una copia separada que podria
     * desincronizarse. No sustituye la validacion de {@link #transition}
     * (que ademas comprueba segregacion de funciones): es una capa adicional,
     * no la unica.
     */
    public boolean isTransitionAllowed(NonConformanceStatus from, NonConformanceStatus to, Role role) {
        return RULES.stream().anyMatch(r -> r.from() == from && r.to() == to && r.allowedRoles().contains(role));
    }
}
