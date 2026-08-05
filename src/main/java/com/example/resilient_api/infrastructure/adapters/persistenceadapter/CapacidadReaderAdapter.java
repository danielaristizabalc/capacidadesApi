package com.example.resilient_api.infrastructure.adapters.persistenceadapter;

import com.example.resilient_api.domain.enums.TechnicalMessage;
import com.example.resilient_api.domain.exceptions.BusinessException;
import com.example.resilient_api.domain.model.Capacidad;
import com.example.resilient_api.domain.model.CapacidadPageResult;
import com.example.resilient_api.domain.model.CapacidadResumen;
import com.example.resilient_api.domain.model.TechnologyInfo;
import com.example.resilient_api.domain.spi.CapacidadReaderPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.r2dbc.core.DatabaseClient;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@RequiredArgsConstructor
@Slf4j
public class CapacidadReaderAdapter implements CapacidadReaderPort {

    private static final String NOMBRE_COLUMN = "nombre";
    private static final String SORT_BY_TECHNOLOGY_COUNT = "cantidadTecnologias";
    private static final int MIN_PAGE_INDEX = 0;
    private static final int MIN_PAGE_SIZE = 1;
    private static final String DESC_SORT = "DESC";
    private static final String ASC_SORT = "ASC";
    private static final String COLUMN_ID = "id";
    private static final String COLUMN_TOTAL = "total";
    private static final String COLUMN_DESCRIPCION = "descripcion";
    private static final String COLUMN_CAPACIDAD_ID = "capacidad_id";
    private static final String COLUMN_TECNOLOGIA_ID = "tecnologia_id";

    private final DatabaseClient databaseClient;

    @Override
    public Mono<CapacidadPageResult> findPage(int page, int size, String sortBy, String sortDirection) {
        if (page < MIN_PAGE_INDEX || size < MIN_PAGE_SIZE) {
            return Mono.error(new BusinessException(TechnicalMessage.INVALID_PARAMETERS));
        }

        log.info("Buscando capacidades - página: {}, tamaño: {}, sortBy: {}, sortDirection: {}",
                page, size, sortBy, sortDirection);

        String normalizedSortBy = normalizeSortBy(sortBy);
        String normalizedSortDirection = normalizeSortDirection(sortDirection);
        long offset = (long) page * size;

        Mono<Long> totalElementsMono = fetchTotalElements();
        Mono<List<Capacidad>> pageCapacidadesMono = fetchCapacidadesPage(size, offset, normalizedSortBy, normalizedSortDirection);

        return Mono.zip(totalElementsMono, pageCapacidadesMono)
                .flatMap(tuple -> buildPageResult(tuple.getT1(), tuple.getT2(), page, size));
    }

    @Override
    public Mono<List<Capacidad>> findByIds(List<Long> capacidadIds) {
        List<Long> normalizedIds = capacidadIds == null ? List.of() : capacidadIds.stream()
                .filter(Objects::nonNull)
                .distinct()
                .toList();

        log.info("Buscando capacidades por ids: {}", normalizedIds);

        if (normalizedIds.isEmpty()) {
            return Mono.just(List.of());
        }

        return fetchCapacidadesByIds(normalizedIds)
                .flatMap(capacidades -> {
                    if (capacidades.isEmpty()) {
                        return Mono.just(List.of());
                    }

                    List<Long> foundIds = capacidades.stream()
                            .map(Capacidad::id)
                            .toList();

                    return fetchTechnologyRelations(foundIds)
                            .map(relations -> mapCapacidadesByIds(normalizedIds, capacidades, relations));
                });
    }

    @Override
    public Mono<List<Long>> findOrphanTechnologyIdsByCapacidadIds(List<Long> capacidadIds) {
        List<Long> normalizedIds = capacidadIds == null ? List.of() : capacidadIds.stream()
                .filter(Objects::nonNull)
                .distinct()
                .toList();

        log.info("Buscando tecnologías huérfanas para capacidades: {}", normalizedIds);

        if (normalizedIds.isEmpty()) {
            return Mono.just(List.of());
        }

        String inClause = normalizedIds.stream()
                .map(id -> ":id_" + id)
                .collect(Collectors.joining(", "));

        String query = "SELECT DISTINCT ct.tecnologia_id " +
                "FROM capacidad_tecnologia ct " +
                "WHERE ct.capacidad_id IN (" + inClause + ") " +
                "AND ct.tecnologia_id NOT IN (" +
                "    SELECT DISTINCT tecnologia_id " +
                "    FROM capacidad_tecnologia " +
                "    WHERE capacidad_id NOT IN (" + inClause + ")" +
                ")";

        DatabaseClient.GenericExecuteSpec spec = databaseClient.sql(query);
        for (Long capacidadId : normalizedIds) {
            spec = spec.bind("id_" + capacidadId, capacidadId);
        }

        return spec.map((row, metadata) -> row.get(COLUMN_TECNOLOGIA_ID, Long.class))
                .all()
                .collectList();
    }

    @Override
    public Mono<List<Long>> findSharedTechnologyIdsByCapacidadIds(List<Long> capacidadIds) {
        List<Long> normalizedIds = capacidadIds == null ? List.of() : capacidadIds.stream()
                .filter(Objects::nonNull)
                .distinct()
                .toList();

        log.info("Buscando tecnologías compartidas para capacidades: {}", normalizedIds);

        if (normalizedIds.isEmpty()) {
            return Mono.just(List.of());
        }

        String inClause = normalizedIds.stream()
                .map(id -> ":id_" + id)
                .collect(Collectors.joining(", "));

        String query = "SELECT DISTINCT ct.tecnologia_id " +
                "FROM capacidad_tecnologia ct " +
                "WHERE ct.capacidad_id IN (" + inClause + ") " +
                "AND EXISTS (" +
                "    SELECT 1 " +
                "    FROM capacidad_tecnologia ct2 " +
                "    WHERE ct2.tecnologia_id = ct.tecnologia_id " +
                "    AND ct2.capacidad_id NOT IN (" + inClause + ")" +
                ")";

        DatabaseClient.GenericExecuteSpec spec = databaseClient.sql(query);
        for (Long capacidadId : normalizedIds) {
            spec = spec.bind("id_" + capacidadId, capacidadId);
        }

        return spec.map((row, metadata) -> row.get(COLUMN_TECNOLOGIA_ID, Long.class))
                .all()
                .collectList();
    }

    private Mono<Long> fetchTotalElements() {
        return databaseClient.sql("SELECT COUNT(*) AS total FROM capacidad")
                .map((row, metadata) -> row.get(COLUMN_TOTAL, Long.class))
                .one()
                .defaultIfEmpty(0L);
    }

    private Mono<List<Capacidad>> fetchCapacidadesPage(int size, long offset, String sortBy, String sortDirection) {
        return databaseClient.sql(buildPageQuery(sortBy, sortDirection))
                .bind("limit", size)
                .bind("offset", offset)
                .map((row, metadata) -> new Capacidad(
                        row.get(COLUMN_ID, Long.class),
                        row.get(NOMBRE_COLUMN, String.class),
                        row.get(COLUMN_DESCRIPCION, String.class),
                        List.of()))
                .all()
                .collectList();
    }

    private Mono<List<Capacidad>> fetchCapacidadesByIds(List<Long> capacidadIds) {
        String inClause = capacidadIds.stream()
                .map(id -> ":id_" + id)
                .collect(Collectors.joining(", "));

        String query = "SELECT id, nombre, descripcion FROM capacidad WHERE id IN (" + inClause + ")";

        DatabaseClient.GenericExecuteSpec spec = databaseClient.sql(query);
        for (Long capacidadId : capacidadIds) {
            spec = spec.bind("id_" + capacidadId, capacidadId);
        }

        return spec.map((row, metadata) -> new Capacidad(
                        row.get(COLUMN_ID, Long.class),
                        row.get(NOMBRE_COLUMN, String.class),
                        row.get(COLUMN_DESCRIPCION, String.class),
                        List.of()))
                .all()
                .collectList();
    }

    private Mono<CapacidadPageResult> buildPageResult(long totalElements, List<Capacidad> pageCapacidades,
                                                      long page, long size) {
        long totalPages = size == 0 ? 0 : (long) Math.ceil((double) totalElements / size);

        if (pageCapacidades.isEmpty()) {
            log.debug("No se encontraron capacidades en la página {}", page);
            return Mono.just(new CapacidadPageResult(List.of(), page, size, totalElements, totalPages));
        }

        List<Long> capacidadIds = pageCapacidades.stream()
                .map(Capacidad::id)
                .toList();

        log.debug("Encontradas {} capacidades, obteniendo relaciones de tecnologías", pageCapacidades.size());

        return fetchTechnologyRelations(capacidadIds)
                .map(relations -> mapToPageResult(pageCapacidades, relations, page, size, totalElements, totalPages));
    }

    private Mono<Map<Long, List<Long>>> fetchTechnologyRelations(List<Long> capacidadIds) {
        if (capacidadIds.isEmpty()) {
            return Mono.just(Map.of());
        }

        String inClause = capacidadIds.stream()
                .map(id -> ":id_" + id)
                .collect(Collectors.joining(", "));

        String query = "SELECT capacidad_id, tecnologia_id FROM capacidad_tecnologia WHERE capacidad_id IN (" + inClause + ")";

        DatabaseClient.GenericExecuteSpec spec = databaseClient.sql(query);
        for (Long capacidadId : capacidadIds) {
            spec = spec.bind("id_" + capacidadId, capacidadId);
        }

        return spec.map((row, metadata) -> Map.entry(
                        row.get(COLUMN_CAPACIDAD_ID, Long.class),
                        row.get(COLUMN_TECNOLOGIA_ID, Long.class)))
                .all()
                .collectList()
                .map(entries -> entries.stream().collect(Collectors.groupingBy(
                        Map.Entry::getKey,
                        Collectors.mapping(Map.Entry::getValue, Collectors.toList()))));
    }

    private CapacidadPageResult mapToPageResult(List<Capacidad> pageCapacidades,
                                                Map<Long, List<Long>> relations,
                                                long page, long size,
                                                long totalElements, long totalPages) {
        return new CapacidadPageResult(
                pageCapacidades.stream()
                        .map(capacidad -> new CapacidadResumen(
                                capacidad.id(),
                                capacidad.nombre(),
                                capacidad.descripcion(),
                                relations.getOrDefault(capacidad.id(), List.of()).size(),
                                relations.getOrDefault(capacidad.id(), List.of()).stream()
                                        .map(technologyId -> new TechnologyInfo(technologyId, null))
                                        .toList()))
                        .toList(),
                page, size, totalElements, totalPages);
    }

    private List<Capacidad> mapCapacidadesByIds(List<Long> requestedIds,
                                                List<Capacidad> capacidades,
                                                Map<Long, List<Long>> relations) {
        Map<Long, Capacidad> capacidadesById = capacidades.stream()
                .collect(Collectors.toMap(Capacidad::id, capacidad -> capacidad));

        return requestedIds.stream()
                .map(capacidadId -> capacidadesById.get(capacidadId))
                .filter(Objects::nonNull)
                .map(capacidad -> new Capacidad(
                        capacidad.id(),
                        capacidad.nombre(),
                        capacidad.descripcion(),
                        relations.getOrDefault(capacidad.id(), List.of())))
                .toList();
    }

    private String buildPageQuery(String sortBy, String sortDirection) {
        String orderClause = NOMBRE_COLUMN.equals(sortBy)
                ? "c.nombre " + sortDirection
                : "COALESCE(tc.technology_count, 0) " + sortDirection + ", c.nombre ASC";

        return "SELECT c.id, c.nombre, c.descripcion, COALESCE(tc.technology_count, 0) AS technology_count " +
                "FROM capacidad c " +
                "LEFT JOIN (SELECT capacidad_id, COUNT(*) AS technology_count FROM capacidad_tecnologia GROUP BY capacidad_id) tc " +
                "ON c.id = tc.capacidad_id " +
                "ORDER BY " + orderClause + " " +
                "LIMIT :limit OFFSET :offset";
    }

    private String normalizeSortBy(String sortBy) {
        if (SORT_BY_TECHNOLOGY_COUNT.equalsIgnoreCase(sortBy) ||
                "tecnologias".equalsIgnoreCase(sortBy)) {
            return SORT_BY_TECHNOLOGY_COUNT;
        }
        return NOMBRE_COLUMN;
    }

    private String normalizeSortDirection(String sortDirection) {
        return DESC_SORT.equalsIgnoreCase(sortDirection) ? DESC_SORT : ASC_SORT;
    }
}