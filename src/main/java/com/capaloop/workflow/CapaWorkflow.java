package com.capaloop.workflow;

import com.capaloop.domain.AuditEntry;
import com.capaloop.domain.Capa;
import com.capaloop.domain.CapaStatus;
import com.capaloop.domain.EntityType;
import com.capaloop.domain.Role;

import java.util.List;
import java.util.Objects;
import java.util.Set;

import static com.capaloop.domain.CapaStatus.*;
import static com.capaloop.domain.Role.*;

/**
 * Maquina de estados de una Capa. Dado el estado actual, el rol bajo el
 * que actua el usuario y la transicion solicitada, decide si es valida.
 * Si lo es, aplica el nuevo estado sobre la entidad y devuelve el
 * {@link AuditEntry} correspondiente: nunca hay transicion sin auditoria.
 */
public class CapaWorkflow {

    private record TransitionRule(CapaStatus from, CapaStatus to, Set<Role> allowedRoles) {
    }

    private static final List<TransitionRule> RULES = List.of(
            new TransitionRule(DRAFT, SUBMITTED, Set.of(REPORTER)),
            new TransitionRule(SUBMITTED, UNDER_REVIEW, Set.of(QUALITY_MANAGER)),
            new TransitionRule(SUBMITTED, APPROVED, Set.of(QUALITY_MANAGER)),
            new TransitionRule(SUBMITTED, REJECTED, Set.of(QUALITY_MANAGER)),
            new TransitionRule(UNDER_REVIEW, APPROVED, Set.of(QUALITY_MANAGER)),
            new TransitionRule(UNDER_REVIEW, REJECTED, Set.of(QUALITY_MANAGER)),
            new TransitionRule(APPROVED, IN_PROGRESS, Set.of(DEPARTMENT_OWNER)),
            new TransitionRule(IN_PROGRESS, PENDING_VERIFICATION, Set.of(DEPARTMENT_OWNER)),
            new TransitionRule(PENDING_VERIFICATION, VERIFIED, Set.of(AUDITOR)),
            new TransitionRule(PENDING_VERIFICATION, REWORK_REQUIRED, Set.of(AUDITOR)),
            new TransitionRule(REWORK_REQUIRED, IN_PROGRESS, Set.of(DEPARTMENT_OWNER)),
            new TransitionRule(VERIFIED, CLOSED, Set.of(QUALITY_MANAGER)),
            new TransitionRule(REJECTED, CLOSED, Set.of(QUALITY_MANAGER))
    );

    /**
     * Intenta transicionar la CAPA al estado destino.
     *
     * @param capa       la entidad a transicionar
     * @param target     el estado destino solicitado
     * @param actorId    identificador de quien realiza la accion
     * @param actorRole  el UNICO rol bajo el que actua en esta llamada
     * @param comment    comentario opcional (puede ser null)
     * @return el AuditEntry generado por la transicion
     * @throws InvalidTransitionException     si la transicion no existe o el rol no esta autorizado
     * @throws SelfApprovalNotAllowedException si quien aprueba/rechaza es quien creo la CAPA
     */
    public AuditEntry transition(Capa capa, CapaStatus target, String actorId, Role actorRole, String comment) {
        Objects.requireNonNull(capa, "capa");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(actorId, "actorId");
        Objects.requireNonNull(actorRole, "actorRole");

        CapaStatus current = capa.getStatus();

        TransitionRule rule = RULES.stream()
                .filter(r -> r.from() == current && r.to() == target)
                .findFirst()
                .orElseThrow(() -> new InvalidTransitionException(
                        "No existe una transicion valida de %s a %s para una CAPA".formatted(current, target)));

        if (!rule.allowedRoles().contains(actorRole)) {
            throw new InvalidTransitionException(
                    "El rol %s no esta autorizado a transicionar una CAPA de %s a %s (roles permitidos: %s)"
                            .formatted(actorRole, current, target, rule.allowedRoles()));
        }

        if ((target == APPROVED || target == REJECTED) && actorId.equals(capa.getCreatedBy())) {
            throw new SelfApprovalNotAllowedException(
                    "El actor '%s' no puede aprobar ni rechazar una CAPA que el mismo creo/envio".formatted(actorId));
        }

        capa.setStatus(target);

        return AuditEntry.of(EntityType.CAPA, capa.getId(), current.name(), target.name(), actorId, actorRole, comment);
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
    public boolean isTransitionAllowed(CapaStatus from, CapaStatus to, Role role) {
        return RULES.stream().anyMatch(r -> r.from() == from && r.to() == to && r.allowedRoles().contains(role));
    }
}
