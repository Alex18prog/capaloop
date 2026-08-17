package com.capaloop.dto;

/** targetStatus se parsea contra NonConformanceStatus o CapaStatus segun el endpoint. */
public record TransitionRequest(String targetStatus, String comment) {
}
