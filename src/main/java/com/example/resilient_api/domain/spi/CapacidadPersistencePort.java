package com.example.resilient_api.domain.spi;

import com.example.resilient_api.domain.model.Capacidad;
import reactor.core.publisher.Mono;

import java.util.List;

public interface CapacidadPersistencePort {
    Mono<Capacidad> save(Capacidad capacidad);

    Mono<Boolean> hasAnyTechnologyAssigned(List<Long> technologyIds);
}