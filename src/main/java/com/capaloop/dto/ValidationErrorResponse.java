package com.capaloop.dto;

import java.util.Map;

/** fields: nombre de campo -> motivo por el que no paso la validacion. */
public record ValidationErrorResponse(String error, Map<String, String> fields) {
}
