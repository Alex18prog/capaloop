package com.capaloop.service;

import com.capaloop.workflow.InvalidTransitionException;

/**
 * Se lanza cuando alguien intenta cerrar manualmente una NonConformance en
 * APPROVED mientras alguna CAPA vinculada todavia no llego a VERIFIED ni a
 * CLOSED. Extiende InvalidTransitionException porque semanticamente lo es
 * (una transicion que la Fase 1 permitiria por rol, pero que la Fase 2
 * bloquea por una regla de negocio adicional): se mapea al mismo 400 que
 * el resto de transiciones invalidas.
 */
public class PendingCorrectiveActionException extends InvalidTransitionException {

    public PendingCorrectiveActionException(String message) {
        super(message);
    }
}
