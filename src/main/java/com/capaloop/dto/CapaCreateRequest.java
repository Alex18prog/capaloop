package com.capaloop.dto;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

public record CapaCreateRequest(
        @NotEmpty(message = "hay que vincular al menos una NonConformance")
        List<String> nonConformanceIds,

        @NotBlank(message = "el analisis de causa raiz no puede estar vacio") @Size(max = 4000, message = "no puede superar 4000 caracteres")
        String rootCauseAnalysis,

        @NotBlank(message = "la accion propuesta no puede estar vacia") @Size(max = 4000, message = "no puede superar 4000 caracteres")
        String proposedAction,

        @NotBlank(message = "hay que asignar un responsable")
        String assignedTo,

        @NotNull(message = "la fecha limite es obligatoria") @FutureOrPresent(message = "la fecha limite no puede ser pasada")
        LocalDate dueDate
) {
}
