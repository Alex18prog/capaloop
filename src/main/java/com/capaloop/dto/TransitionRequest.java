package com.capaloop.dto;

import jakarta.validation.constraints.NotBlank;

/** targetStatus se parsea contra NonConformanceStatus o CapaStatus segun el endpoint. */
public record TransitionRequest(
        @NotBlank(message = "el estado destino es obligatorio")
        String targetStatus,

        String comment
) {
}
