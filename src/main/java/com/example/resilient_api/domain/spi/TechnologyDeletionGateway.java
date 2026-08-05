package com.example.resilient_api.domain.spi;

import reactor.core.publisher.Mono;

import java.util.List;

public interface TechnologyDeletionGateway {

    Mono<Void> deleteTechnologies(List<Long> technologyIds);
}