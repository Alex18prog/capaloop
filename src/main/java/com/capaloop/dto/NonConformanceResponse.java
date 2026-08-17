package com.capaloop.dto;

import com.capaloop.domain.NonConformance;
import com.capaloop.domain.NonConformanceStatus;
import com.capaloop.domain.Severity;

import java.time.LocalDateTime;

public record NonConformanceResponse(
        String id,
        String title,
        String description,
        String reportedBy,
        LocalDateTime reportedAt,
        Severity severity,
        NonConformanceStatus status
) {
    public static NonConformanceResponse from(NonConformance nc) {
        return new NonConformanceResponse(nc.getId(), nc.getTitle(), nc.getDescription(), nc.getReportedBy(),
                nc.getReportedAt(), nc.getSeverity(), nc.getStatus());
    }
}
