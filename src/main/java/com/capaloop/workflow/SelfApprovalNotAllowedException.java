package com.capaloop.workflow;

/**
 * Se lanza cuando quien creo/envio una entidad intenta aprobarla o
 * rechazarla el mismo, sea cual sea el rol bajo el que actue. La
 * segregacion de funciones se comprueba de forma explicita e
 * independiente del chequeo de rol: tener el rol correcto no basta.
 */
public class SelfApprovalNotAllowedException extends InvalidTransitionException {

    public SelfApprovalNotAllowedException(String message) {
        super(message);
    }
}
