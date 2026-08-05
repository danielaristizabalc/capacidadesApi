package com.example.resilient_api.domain.spi;

import com.example.resilient_api.domain.model.Capacidad;
import com.example.resilient_api.domain.model.CapacidadPageResult;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * Puerto de lectura para consultas de Capacidades.
 * Responsabilidades: listar y paginar capacidades con sus tecnologías asociadas.
 */
public interface CapacidadReaderPort {
    
    /**
     * Obtiene una página de capacidades ordenadas según los criterios especificados.
     * 
     * @param page número de página (base 0)
     * @param size tamaño de página
     * @param sortBy campo de ordenamiento: "nombre" o "cantidadTecnologias"
     * @param sortDirection dirección: "asc" o "desc"
     * @return Mono con el resultado paginado de capacidades
     */
    Mono<CapacidadPageResult> findPage(int page, int size, String sortBy, String sortDirection);

    /**
     * Obtiene las capacidades solicitadas conservando el orden recibido.
     *
     * @param capacidadIds identificadores de capacidades a consultar
     * @return Mono con la lista de capacidades encontradas
     */
    Mono<List<Capacidad>> findByIds(List<Long> capacidadIds);

    /**
     * Obtiene las tecnologias que quedarían huérfanas luego de eliminar las capacidades indicadas.
     *
     * @param capacidadIds identificadores de capacidades que se eliminarán
     * @return Mono con los ids de tecnologías que no quedan asociadas a otras capacidades
     */
    Mono<List<Long>> findOrphanTechnologyIdsByCapacidadIds(List<Long> capacidadIds);

    /**
     * Obtiene las tecnologías que siguen compartidas con otras capacidades fuera del conjunto a eliminar.
     *
     * @param capacidadIds identificadores de capacidades candidatas a eliminar
     * @return Mono con los ids de tecnologías que no se pueden borrar todavía
     */
    Mono<List<Long>> findSharedTechnologyIdsByCapacidadIds(List<Long> capacidadIds);
}
