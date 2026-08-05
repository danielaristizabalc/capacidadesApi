package com.example.resilient_api.infrastructure.adapters.persistenceadapter;

import com.example.resilient_api.domain.model.Capacidad;
import io.r2dbc.spi.Row;
import io.r2dbc.spi.RowMetadata;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.r2dbc.core.FetchSpec;
import org.springframework.r2dbc.core.RowsFetchSpec;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CapacidadWriterAdapterTest {

    private static final String INSERT_CAPACIDAD_SQL = "INSERT INTO capacidad (nombre, descripcion) VALUES (:nombre, :descripcion) RETURNING id";
    private static final String INSERT_RELATION_SQL = "INSERT INTO capacidad_tecnologia (capacidad_id, tecnologia_id) VALUES (:capacidadId, :technologyId)";
    private static final String EXISTS_TECHNOLOGY_SQL = "SELECT tecnologia_id FROM capacidad_tecnologia WHERE tecnologia_id = :technologyId";
    private static final String DELETE_CAPACIDAD_SQL = "DELETE FROM capacidad WHERE id IN (:id_1, :id_2)";
    private static final String PARAM_NOMBRE = "nombre";
    private static final String PARAM_DESCRIPCION = "descripcion";
    private static final String PARAM_CAPACIDAD_ID = "capacidadId";
    private static final String PARAM_TECHNOLOGY_ID = "technologyId";
    private static final String PARAM_ID_1 = "id_1";
    private static final String PARAM_ID_2 = "id_2";
    private static final String COLUMN_ID = "id";

    @Mock
    private DatabaseClient databaseClient;

    @Mock
    private TransactionalOperator transactionalOperator;

    @Mock
    private DatabaseClient.GenericExecuteSpec insertCapacidadSpec;

    @Mock
    private DatabaseClient.GenericExecuteSpec insertRelationSpec;

    @Mock
    private DatabaseClient.GenericExecuteSpec existsTechnologySpec;

    @Mock
    private DatabaseClient.GenericExecuteSpec deleteCapacidadSpec;

    @Mock
    private RowsFetchSpec<Long> insertIdFetchSpec;

    @Mock
    private FetchSpec<Map<String, Object>> relationFetchSpec;

    @Mock
    private FetchSpec<Map<String, Object>> existsTechnologyFetchSpec;

    @Mock
    private FetchSpec<Map<String, Object>> deleteFetchSpec;

    @Mock
    private Row row;

    @Mock
    private RowMetadata rowMetadata;

    @Test
    void debeGuardarCapacidadYRelacionarSusTecnologias() {
        // Given
        Capacidad capacidad = new Capacidad(null, "Capacidad Java", "Gestiona APIs reactivas", List.of(1L, 2L));
        Capacidad capacidadGuardada = new Capacidad(10L, "Capacidad Java", "Gestiona APIs reactivas", List.of(1L, 2L));
        CapacidadWriterAdapter capacidadWriterAdapter = new CapacidadWriterAdapter(databaseClient, transactionalOperator);

        when(transactionalOperator.transactional(any(Mono.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(databaseClient.sql(INSERT_CAPACIDAD_SQL)).thenReturn(insertCapacidadSpec);
        when(insertCapacidadSpec.bind(PARAM_NOMBRE, capacidad.nombre())).thenReturn(insertCapacidadSpec);
        when(insertCapacidadSpec.bind(PARAM_DESCRIPCION, capacidad.descripcion())).thenReturn(insertCapacidadSpec);
        when(insertCapacidadSpec.map(any(BiFunction.class))).thenAnswer(invocation -> {
            @SuppressWarnings("unchecked")
            BiFunction<Row, RowMetadata, Long> mapper = invocation.getArgument(0);
            when(row.get(COLUMN_ID, Long.class)).thenReturn(10L);
            assertThat(mapper.apply(row, rowMetadata)).isEqualTo(10L);
            return insertIdFetchSpec;
        });
        when(insertIdFetchSpec.one()).thenReturn(Mono.just(10L));

        when(databaseClient.sql(INSERT_RELATION_SQL)).thenReturn(insertRelationSpec);
        when(insertRelationSpec.bind(PARAM_CAPACIDAD_ID, 10L)).thenReturn(insertRelationSpec);
        when(insertRelationSpec.bind(PARAM_TECHNOLOGY_ID, 1L)).thenReturn(insertRelationSpec);
        when(insertRelationSpec.bind(PARAM_TECHNOLOGY_ID, 2L)).thenReturn(insertRelationSpec);
        when(insertRelationSpec.fetch()).thenReturn(relationFetchSpec);
        when(relationFetchSpec.rowsUpdated()).thenReturn(Mono.just(1L));

        // When
        Mono<Capacidad> resultMono = capacidadWriterAdapter.save(capacidad);

        // Then
        StepVerifier.create(resultMono)
                .assertNext(result -> {
                    assertThat(result.id()).isEqualTo(capacidadGuardada.id());
                    assertThat(result.nombre()).isEqualTo(capacidadGuardada.nombre());
                    assertThat(result.descripcion()).isEqualTo(capacidadGuardada.descripcion());
                    assertThat(result.tecnologias()).containsExactly(1L, 2L);
                })
                .verifyComplete();

        verify(databaseClient).sql(INSERT_CAPACIDAD_SQL);
        verify(insertCapacidadSpec).bind(PARAM_NOMBRE, capacidad.nombre());
        verify(insertCapacidadSpec).bind(PARAM_DESCRIPCION, capacidad.descripcion());
        verify(insertCapacidadSpec).map(any(BiFunction.class));
        verify(insertIdFetchSpec).one();
        verify(databaseClient, times(2)).sql(INSERT_RELATION_SQL);
        verify(relationFetchSpec, times(2)).rowsUpdated();
    }

    @Test
    void debeRetornarTrueCuandoAlgunaTecnologiaYaEstaAsignada() {
        // Given
        List<Long> technologyIds = List.of(1L, 2L, 3L);
        CapacidadWriterAdapter capacidadWriterAdapter = new CapacidadWriterAdapter(databaseClient, transactionalOperator);

        when(databaseClient.sql(EXISTS_TECHNOLOGY_SQL)).thenReturn(existsTechnologySpec);
        when(existsTechnologySpec.bind(PARAM_TECHNOLOGY_ID, 1L)).thenReturn(existsTechnologySpec);
        when(existsTechnologySpec.bind(PARAM_TECHNOLOGY_ID, 2L)).thenReturn(existsTechnologySpec);
        when(existsTechnologySpec.fetch()).thenReturn(existsTechnologyFetchSpec);
        when(existsTechnologyFetchSpec.first()).thenReturn(Mono.empty(), Mono.just(Map.of(PARAM_TECHNOLOGY_ID, 2L)));

        // When
        Mono<Boolean> resultMono = capacidadWriterAdapter.hasAnyTechnologyAssigned(technologyIds);

        // Then
        StepVerifier.create(resultMono)
                .expectNext(true)
                .verifyComplete();

        verify(databaseClient, times(2)).sql(EXISTS_TECHNOLOGY_SQL);
        verify(existsTechnologySpec).bind(PARAM_TECHNOLOGY_ID, 1L);
        verify(existsTechnologySpec).bind(PARAM_TECHNOLOGY_ID, 2L);
        verify(existsTechnologyFetchSpec, times(2)).first();
    }

    @Test
    void debeRetornarFalseCuandoNingunaTecnologiaEstaAsignada() {
        // Given
        List<Long> technologyIds = List.of(4L, 5L);
        CapacidadWriterAdapter capacidadWriterAdapter = new CapacidadWriterAdapter(databaseClient, transactionalOperator);

        when(databaseClient.sql(EXISTS_TECHNOLOGY_SQL)).thenReturn(existsTechnologySpec);
        when(existsTechnologySpec.bind(PARAM_TECHNOLOGY_ID, 4L)).thenReturn(existsTechnologySpec);
        when(existsTechnologySpec.bind(PARAM_TECHNOLOGY_ID, 5L)).thenReturn(existsTechnologySpec);
        when(existsTechnologySpec.fetch()).thenReturn(existsTechnologyFetchSpec);
        when(existsTechnologyFetchSpec.first()).thenReturn(Mono.empty(), Mono.empty());

        // When
        Mono<Boolean> resultMono = capacidadWriterAdapter.hasAnyTechnologyAssigned(technologyIds);

        // Then
        StepVerifier.create(resultMono)
                .expectNext(false)
                .verifyComplete();

        verify(databaseClient, times(2)).sql(EXISTS_TECHNOLOGY_SQL);
        verify(existsTechnologySpec).bind(PARAM_TECHNOLOGY_ID, 4L);
        verify(existsTechnologySpec).bind(PARAM_TECHNOLOGY_ID, 5L);
        verify(existsTechnologyFetchSpec, times(2)).first();
        verify(transactionalOperator, never()).transactional(any(Mono.class));
        verifyNoInteractions(row, rowMetadata);
    }

    @Test
    void debeEliminarCapacidadesCuandoExistenTodosLosIdsSolicitados() {
        // Given
        List<Long> capacidadIds = List.of(1L, 2L);
        CapacidadWriterAdapter capacidadWriterAdapter = new CapacidadWriterAdapter(databaseClient, transactionalOperator);

        when(transactionalOperator.transactional(any(Mono.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(databaseClient.sql(DELETE_CAPACIDAD_SQL)).thenReturn(deleteCapacidadSpec);
        when(deleteCapacidadSpec.bind(PARAM_ID_1, 1L)).thenReturn(deleteCapacidadSpec);
        when(deleteCapacidadSpec.bind(PARAM_ID_2, 2L)).thenReturn(deleteCapacidadSpec);
        when(deleteCapacidadSpec.fetch()).thenReturn(deleteFetchSpec);
        when(deleteFetchSpec.rowsUpdated()).thenReturn(Mono.just(2L));

        // When
        Mono<Void> resultMono = capacidadWriterAdapter.deleteByIds(capacidadIds);

        // Then
        StepVerifier.create(resultMono)
                .verifyComplete();

        verify(databaseClient).sql(DELETE_CAPACIDAD_SQL);
        verify(deleteCapacidadSpec).bind(PARAM_ID_1, 1L);
        verify(deleteCapacidadSpec).bind(PARAM_ID_2, 2L);
        verify(deleteFetchSpec).rowsUpdated();
        verify(transactionalOperator).transactional(any(Mono.class));
    }
}