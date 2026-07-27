package com.example.resilient_api.domain.spi;

import reactor.core.publisher.Mono;

import java.util.List;

public interface TechnologyValidatorGateway {
    Mono<List<Long>> validateTechnologies(List<Long> technologyIds);
}