package com.example.resilient_api.infrastructure.adapters.technologyvalidatoradapter.dto;

import java.util.List;

public record TechnologyValidationRequest(List<Long> idTecnologies) {
}