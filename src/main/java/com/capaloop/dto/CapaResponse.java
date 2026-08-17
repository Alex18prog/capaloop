package com.capaloop.dto;

import com.capaloop.domain.Capa;
import com.capaloop.domain.CapaStatus;
import com.capaloop.domain.NonConformance;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record CapaResponse(
        String id,
        List<String> nonConformanceIds,
        String rootCauseAnalysis,
        String proposedAction,
        String assignedTo,
        LocalDate dueDate,
        String createdBy,
        LocalDateTime createdAt,
        CapaStatus status
) {
    public static CapaResponse from(Capa capa) {
        List<String> ncIds = capa.getNonConformances().stream().map(NonConformance::getId).sorted().toList();
        return new CapaResponse(capa.getId(), ncIds, capa.getRootCauseAnalysis(), capa.getProposedAction(),
                capa.getAssignedTo(), capa.getDueDate(), capa.getCreatedBy(), capa.getCreatedAt(), capa.getStatus());
    }
}
