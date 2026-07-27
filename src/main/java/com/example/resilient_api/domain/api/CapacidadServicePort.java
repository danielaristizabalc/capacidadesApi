package com.example.resilient_api.domain.api;

import com.example.resilient_api.domain.model.Capacidad;
import reactor.core.publisher.Mono;

public interface CapacidadServicePort {
    Mono<Capacidad> registerCapacidad(Capacidad capacidad);
}