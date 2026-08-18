package com.capaloop.dto;

import com.capaloop.domain.Severity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record NonConformanceCreateRequest(
        @NotBlank(message = "el titulo no puede estar vacio") @Size(max = 200, message = "el titulo no puede superar 200 caracteres")
        String title,

        @NotBlank(message = "la descripcion no puede estar vacia") @Size(max = 4000, message = "la descripcion no puede superar 4000 caracteres")
        String description,

        @NotNull(message = "la severidad es obligatoria")
        Severity severity
) {
}
