package com.example.resilient_api.domain.model;

import java.util.List;

public record CapacidadPageResult(List<CapacidadResumen> content, long page, long size, long totalElements, long totalPages) {
}