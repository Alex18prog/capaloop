package com.capaloop.dto;

import com.capaloop.domain.Severity;

public record NonConformanceCreateRequest(String title, String description, Severity severity) {
}
