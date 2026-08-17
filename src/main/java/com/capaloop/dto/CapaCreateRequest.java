package com.capaloop.dto;

import java.time.LocalDate;
import java.util.List;

public record CapaCreateRequest(
        List<String> nonConformanceIds,
        String rootCauseAnalysis,
        String proposedAction,
        String assignedTo,
        LocalDate dueDate
) {
}
