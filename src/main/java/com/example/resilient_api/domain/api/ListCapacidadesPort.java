package com.example.resilient_api.domain.api;

import com.example.resilient_api.domain.model.CapacidadPageResult;
import reactor.core.publisher.Mono;

/**
 * Puerto de servicio para listado de Capacidades.
 */
public interface ListCapacidadesPort {
    
    /**
     * Lista capacidades de forma paginada con sus tecnologías.
     * 
     * @param page número de página (base 0)
     * @param size tamaño de página
     * @param sortBy campo de ordenamiento
     * @param sortDirection dirección de ordenamiento
     * @return Mono con el resultado paginado
     */
    Mono<CapacidadPageResult> listCapacidades(long page, long size, String sortBy, String sortDirection);
}
