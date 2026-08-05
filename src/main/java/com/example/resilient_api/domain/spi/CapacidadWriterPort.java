package com.example.resilient_api.domain.spi;

import com.example.resilient_api.domain.model.Capacidad;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * Puerto de escritura para operaciones de persistencia de Capacidades.
 * Responsabilidades: guardar capacidades y validar tecnologías asignadas.
 */
public interface CapacidadWriterPort {
    
    /**
     * Guarda una nueva capacidad junto con sus relaciones de tecnologías.
     * 
     * @param capacidad la capacidad a guardar
     * @return Mono con la capacidad guardada (incluye ID generado)
     */
    Mono<Capacidad> save(Capacidad capacidad);
    
    /**
     * Verifica si alguna de las tecnologías especificadas ya está asignada a una capacidad.
     * 
     * @param technologyIds lista de IDs de tecnologías a verificar
     * @return Mono<Boolean> true si al menos una tecnología ya está asignada
     */
    Mono<Boolean> hasAnyTechnologyAssigned(List<Long> technologyIds);

    /**
     * Elimina capacidades por ids.
     *
     * @param capacidadIds ids de capacidades a eliminar
     * @return Mono vacío cuando la operación finaliza correctamente
     */
    Mono<Void> deleteByIds(List<Long> capacidadIds);
}
