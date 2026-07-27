package com.example.resilient_api.infrastructure.adapters.persistenceadapter;

import com.example.resilient_api.domain.model.Capacidad;
import com.example.resilient_api.domain.spi.CapacidadPersistencePort;
import lombok.RequiredArgsConstructor;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;

@RequiredArgsConstructor
public class CapacidadPersistenceAdapter implements CapacidadPersistencePort {

    private final DatabaseClient databaseClient;
    private final TransactionalOperator transactionalOperator;

    @Override
    public Mono<Capacidad> save(Capacidad capacidad) {
        List<Long> technologyIds = capacidad.tecnologias();

        return transactionalOperator.transactional(
                databaseClient.sql("INSERT INTO capacidad (nombre, descripcion) VALUES (:nombre, :descripcion) RETURNING id")
                        .bind("nombre", capacidad.nombre())
                        .bind("descripcion", capacidad.descripcion())
                        .map((row, metadata) -> row.get("id", Long.class))
                        .one()
                        .flatMap(capacidadId -> insertTechnologyRelations(capacidadId, technologyIds)
                                .thenReturn(new Capacidad(capacidadId, capacidad.nombre(), capacidad.descripcion(), capacidad.tecnologias())))
        );
    }

    @Override
    public Mono<Boolean> hasAnyTechnologyAssigned(List<Long> technologyIds) {
        return Flux.fromIterable(technologyIds)
                .flatMap(this::existsTechnologyAssigned)
                .any(Boolean::booleanValue);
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
                .concatMap(technologyId -> databaseClient.sql("INSERT INTO capacidad_tecnologia (capacidad_id, tecnologia_id) VALUES (:capacidadId, :technologyId)")
                        .bind("capacidadId", capacidadId)
                        .bind("technologyId", technologyId)
                        .fetch()
                        .rowsUpdated())
                .then();
    }
}