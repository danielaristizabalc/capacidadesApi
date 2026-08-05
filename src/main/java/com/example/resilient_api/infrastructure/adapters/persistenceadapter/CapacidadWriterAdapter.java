package com.example.resilient_api.infrastructure.adapters.persistenceadapter;

import com.example.resilient_api.domain.model.Capacidad;
import com.example.resilient_api.domain.spi.CapacidadWriterPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Objects;


@RequiredArgsConstructor
@Slf4j
public class CapacidadWriterAdapter implements CapacidadWriterPort {

    private static final String NOMBRE_COLUMN = "nombre";

    private final DatabaseClient databaseClient;
    private final TransactionalOperator transactionalOperator;

    @Override
    public Mono<Capacidad> save(Capacidad capacidad) {
        List<Long> technologyIds = capacidad.tecnologias();

        log.info("Guardando capacidad: {} con {} tecnologías", capacidad.nombre(), technologyIds.size());

        return transactionalOperator.transactional(
                databaseClient.sql("INSERT INTO capacidad (nombre, descripcion) VALUES (:nombre, :descripcion) RETURNING id")
                        .bind(NOMBRE_COLUMN, capacidad.nombre())
                        .bind("descripcion", capacidad.descripcion())
                        .map((row, metadata) -> row.get("id", Long.class))
                        .one()
                        .flatMap(capacidadId -> insertTechnologyRelations(capacidadId, technologyIds)
                                .doOnSuccess(v -> log.info("Capacidad guardada exitosamente con ID: {}", capacidadId))
                                .thenReturn(new Capacidad(capacidadId, capacidad.nombre(), capacidad.descripcion(), capacidad.tecnologias())))
        );
    }

    @Override
    public Mono<Boolean> hasAnyTechnologyAssigned(List<Long> technologyIds) {
        log.debug("Verificando si alguna tecnología ya está asignada: {}", technologyIds);

        return Flux.fromIterable(technologyIds)
                .flatMap(this::existsTechnologyAssigned)
                .any(Boolean::booleanValue)
                .doOnNext(assigned -> {
                    if (assigned) {
                        log.warn("Al menos una tecnología ya está asignada a una capacidad");
                    }
                });
    }

    @Override
    public Mono<Void> deleteByIds(List<Long> capacidadIds) {
        List<Long> normalizedIds = capacidadIds.stream()
                .filter(Objects::nonNull)
                .distinct()
                .toList();

        if (normalizedIds.isEmpty()) {
            return Mono.empty();
        }

        String inClause = normalizedIds.stream()
                .map(id -> ":id_" + id)
                .reduce((left, right) -> left + ", " + right)
                .orElse("");

        String query = "DELETE FROM capacidad WHERE id IN (" + inClause + ")";

        DatabaseClient.GenericExecuteSpec spec = databaseClient.sql(query);
        for (Long capacidadId : normalizedIds) {
            spec = spec.bind("id_" + capacidadId, capacidadId);
        }

        return transactionalOperator.transactional(
                spec.fetch()
                        .rowsUpdated()
                        .filter(rowsUpdated -> rowsUpdated == normalizedIds.size())
                        .switchIfEmpty(Mono.error(new IllegalStateException("No se eliminaron todas las capacidades solicitadas")))
                        .then()
        );
    }

    private Mono<Boolean> existsTechnologyAssigned(Long technologyId) {
        return databaseClient.sql("SELECT tecnologia_id FROM capacidad_tecnologia WHERE tecnologia_id = :technologyId")
                .bind("technologyId", technologyId)
                .fetch()
                .first()
                .map(ignore -> true)
                .defaultIfEmpty(false);
    }

    private Mono<Void> insertTechnologyRelations(Long capacidadId, List<Long> technologyIds) {
        return Flux.fromIterable(technologyIds)
                .concatMap(technologyId -> databaseClient.sql(
                        "INSERT INTO capacidad_tecnologia (capacidad_id, tecnologia_id) VALUES (:capacidadId, :technologyId)")
                        .bind("capacidadId", capacidadId)
                        .bind("technologyId", technologyId)
                        .fetch()
                        .rowsUpdated())
                .then();
    }
}
