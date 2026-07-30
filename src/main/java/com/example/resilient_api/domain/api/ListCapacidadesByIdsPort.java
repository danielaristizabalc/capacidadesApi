package com.example.resilient_api.domain.api;

import com.example.resilient_api.domain.model.CapacidadResumen;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * Puerto de servicio para consultar capacidades por identificadores.
 */
public interface ListCapacidadesByIdsPort {

    /**
     * Consulta una lista de capacidades específicas con sus tecnologías asociadas.
     *
     * @param capacidadIds identificadores de las capacidades a consultar
     * @return Mono con las capacidades encontradas y enriquecidas
     */
    Mono<List<CapacidadResumen>> listCapacidadesByIds(List<Long> capacidadIds);
}