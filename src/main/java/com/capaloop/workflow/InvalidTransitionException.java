package com.capaloop.workflow;

/**
 * Se lanza cuando una transicion de estado no existe o el rol que la
 * solicita no esta autorizado para realizarla. Toda transicion invalida
 * debe fallar de forma explicita: nunca en silencio.
 */
public class InvalidTransitionException extends RuntimeException {

    public InvalidTransitionException(String message) {
        super(message);
    }
}
