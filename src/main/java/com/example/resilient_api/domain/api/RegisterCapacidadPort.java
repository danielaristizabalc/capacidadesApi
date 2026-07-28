package com.example.resilient_api.domain.api;

import com.example.resilient_api.domain.model.Capacidad;
import reactor.core.publisher.Mono;

/**
 * Puerto de servicio para registro de Capacidades.
 */
public interface RegisterCapacidadPort {
    
    /**
     * Registra una nueva capacidad validando sus tecnologías.
     * 
     * @param capacidad la capacidad a registrar
     * @return Mono con la capacidad guardada
     */
    Mono<Capacidad> registerCapacidad(Capacidad capacidad);
}
