package com.example.resilient_api.domain.api;

import reactor.core.publisher.Mono;

import java.util.List;

public interface DeleteCapacidadesPort {

    Mono<Void> deleteCapacidades(List<Long> capacidadIds);
}