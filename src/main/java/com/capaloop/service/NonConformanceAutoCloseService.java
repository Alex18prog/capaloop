package com.capaloop.service;

import com.capaloop.domain.AuditEntry;
import com.capaloop.domain.Capa;
import com.capaloop.domain.CapaStatus;
import com.capaloop.domain.NonConformance;
import com.capaloop.domain.NonConformanceStatus;
import com.capaloop.domain.Role;
import com.capaloop.persistence.CapaRepository;
import com.capaloop.persistence.NonConformanceRepository;
import com.capaloop.workflow.NonConformanceWorkflow;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * DECISION DE DISENO (Fase 2, respondiendo a la pregunta abierta de la
 * Fase 1): una NonConformance en APPROVED NO se puede cerrar "porque si".
 * Cerrarla significa declarar que el problema esta resuelto, y eso solo es
 * cierto cuando TODAS las CAPA vinculadas llegaron a VERIFIED (la
 * correccion se comprobo de verdad) o a CLOSED (se cerro administrativamente,
 * p.ej. una CAPA que fue REJECTED y luego archivada).
 *
 * Se implementa como cierre AUTOMATICO: este servicio se invoca justo
 * despues de que una CAPA transiciona a VERIFIED o a CLOSED (ver
 * CapaService#transition). Si esa CAPA era la ultima que le faltaba a una
 * NC en APPROVED, la NC se cierra ella sola en el mismo momento -- nadie
 * tiene que acordarse de hacerlo a mano, que es justo el tipo de paso que
 * un QMS no se puede permitir que dependa de la memoria de una persona.
 *
 * El "actor" del cierre automatico es una cuenta de sistema que actua con
 * rol QUALITY_MANAGER (el unico autorizado a cerrar una NC): se reutiliza
 * la MISMA NonConformanceWorkflow.transition(...) de la Fase 1 sin
 * modificarla ni saltarse ninguna de sus reglas, asi que el cierre
 * automatico queda igual de auditado que uno manual.
 *
 * Como red de seguridad adicional -- por si una NC nunca llega a
 * disparar el cierre automatico, p.ej. porque nunca tuvo ninguna CAPA
 * vinculada -- NonConformanceService#transition bloquea tambien cualquier
 * intento MANUAL de pasar APPROVED -> CLOSED mientras queden CAPA sin
 * VERIFIED/CLOSED (ver PendingCorrectiveActionException). El cierre
 * automatico es el camino normal; el bloqueo manual es la red que evita
 * que alguien fuerce un cierre indebido si el automatico no llegara a saltar.
 */
@Service
public class NonConformanceAutoCloseService {

    static final String SYSTEM_ACTOR = "system:auto-close";

    private final CapaRepository capaRepository;
    private final NonConformanceRepository nonConformanceRepository;
    private final NonConformanceWorkflow workflow;
    private final AuditLogService auditLogService;

    public NonConformanceAutoCloseService(CapaRepository capaRepository,
                                           NonConformanceRepository nonConformanceRepository,
                                           NonConformanceWorkflow workflow,
                                           AuditLogService auditLogService) {
        this.capaRepository = capaRepository;
        this.nonConformanceRepository = nonConformanceRepository;
        this.workflow = workflow;
        this.auditLogService = auditLogService;
    }

    @Transactional
    void tryAutoCloseLinkedNonConformances(Capa capa) {
        for (NonConformance nc : capa.getNonConformances()) {
            if (nc.getStatus() != NonConformanceStatus.APPROVED) {
                continue; // solo se auto-cierra desde APPROVED; cualquier otro estado no aplica
            }
            List<Capa> linked = capaRepository.findByNonConformances_Id(nc.getId());
            boolean allResolved = linked.stream()
                    .allMatch(c -> c.getStatus() == CapaStatus.VERIFIED || c.getStatus() == CapaStatus.CLOSED);
            if (allResolved) {
                AuditEntry entry = workflow.transition(nc, NonConformanceStatus.CLOSED, SYSTEM_ACTOR,
                        Role.QUALITY_MANAGER,
                        "Cierre automatico: todas las CAPA vinculadas alcanzaron VERIFIED/CLOSED");
                nonConformanceRepository.save(nc);
                auditLogService.record(entry);
            }
        }
    }
}
