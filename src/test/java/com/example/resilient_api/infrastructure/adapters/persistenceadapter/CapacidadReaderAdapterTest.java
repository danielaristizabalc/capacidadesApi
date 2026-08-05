package com.example.resilient_api.infrastructure.adapters.persistenceadapter;

import com.example.resilient_api.domain.enums.TechnicalMessage;
import com.example.resilient_api.domain.exceptions.BusinessException;
import com.example.resilient_api.domain.model.Capacidad;
import com.example.resilient_api.domain.model.CapacidadPageResult;
import com.example.resilient_api.domain.model.CapacidadResumen;
import com.example.resilient_api.domain.model.TechnologyInfo;
import io.r2dbc.spi.Row;
import io.r2dbc.spi.RowMetadata;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.r2dbc.core.FetchSpec;
import org.springframework.r2dbc.core.RowsFetchSpec;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiFunction;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.mock;

@ExtendWith(MockitoExtension.class)
class CapacidadReaderAdapterTest {

        private static final String SORT_BY_NOMBRE = "nombre";
        private static final String SORT_BY_TECNOLOGIAS = "tecnologias";
        private static final String SORT_ASC = "asc";
        private static final String SORT_DESC = "desc";
        private static final String LIMIT_PARAM = "limit";
        private static final String OFFSET_PARAM = "offset";
        private static final String COLUMN_TOTAL = "total";
        private static final String COLUMN_ID = "id";
        private static final String COLUMN_NOMBRE = "nombre";
        private static final String COLUMN_DESCRIPCION = "descripcion";
        private static final String COLUMN_CAPACIDAD_ID = "capacidad_id";
        private static final String COLUMN_TECNOLOGIA_ID = "tecnologia_id";
        private static final String SAMPLE_CAPACIDAD_JAVA = "Capacidad Java";
        private static final String SAMPLE_CAPACIDAD_SQL = "Capacidad SQL";
        private static final String SAMPLE_CAPACIDAD_REACTIVA = "Capacidad Reactiva";
        private static final String SAMPLE_GESTIONA_APIS_REACTIVAS = "Gestiona APIs reactivas";
        private static final String SAMPLE_CONSULTA_BASES_DE_DATOS = "Consulta bases de datos";
        private static final String SAMPLE_PROCESA_FLUJOS = "Procesa flujos";
        private static final String SAMPLE_GESTIONA_APIS = "Gestiona APIs";
        private static final String IDS_QUERY = "SELECT id, nombre, descripcion FROM capacidad WHERE id IN (:id_3, :id_1, :id_2)";
        private static final String RELATIONS_QUERY_FOR_PAGE = "SELECT capacidad_id, tecnologia_id FROM capacidad_tecnologia WHERE capacidad_id IN (:id_10, :id_11)";
        private static final String RELATIONS_QUERY_FOR_IDS = "SELECT capacidad_id, tecnologia_id FROM capacidad_tecnologia WHERE capacidad_id IN (:id_1, :id_2, :id_3)";
        private static final String SHARED_TECHNOLOGIES_QUERY = "SELECT DISTINCT ct.tecnologia_id FROM capacidad_tecnologia ct WHERE ct.capacidad_id IN (:id_1, :id_2) AND EXISTS (    SELECT 1     FROM capacidad_tecnologia ct2     WHERE ct2.tecnologia_id = ct.tecnologia_id     AND ct2.capacidad_id NOT IN (:id_1, :id_2))";
        private static final String ORPHAN_TECHNOLOGIES_QUERY = "SELECT DISTINCT ct.tecnologia_id FROM capacidad_tecnologia ct WHERE ct.capacidad_id IN (:id_1, :id_2) AND ct.tecnologia_id NOT IN (    SELECT DISTINCT tecnologia_id     FROM capacidad_tecnologia     WHERE capacidad_id NOT IN (:id_1, :id_2))";

    private static final String COUNT_SQL = "SELECT COUNT(*) AS total FROM capacidad";
    private static final String PAGE_SQL_BY_NOMBRE_ASC =
            "SELECT c.id, c.nombre, c.descripcion, COALESCE(tc.technology_count, 0) AS technology_count FROM capacidad c " +
            "LEFT JOIN (SELECT capacidad_id, COUNT(*) AS technology_count FROM capacidad_tecnologia GROUP BY capacidad_id) tc " +
            "ON c.id = tc.capacidad_id ORDER BY c.nombre ASC LIMIT :limit OFFSET :offset";
    private static final String PAGE_SQL_BY_TECNOLOGIAS_DESC =
            "SELECT c.id, c.nombre, c.descripcion, COALESCE(tc.technology_count, 0) AS technology_count FROM capacidad c " +
            "LEFT JOIN (SELECT capacidad_id, COUNT(*) AS technology_count FROM capacidad_tecnologia GROUP BY capacidad_id) tc " +
            "ON c.id = tc.capacidad_id ORDER BY COALESCE(tc.technology_count, 0) DESC, c.nombre ASC LIMIT :limit OFFSET :offset";

    @Mock
    private DatabaseClient databaseClient;

    @Mock
    private DatabaseClient.GenericExecuteSpec countExecuteSpec;

    @Mock
    private DatabaseClient.GenericExecuteSpec pageExecuteSpec;

    @Mock
    private DatabaseClient.GenericExecuteSpec idsExecuteSpec;

    @Mock
    private DatabaseClient.GenericExecuteSpec relationsExecuteSpec;

    @Mock
    private RowsFetchSpec<Long> countRowsFetchSpec;

    @Mock
    private RowsFetchSpec<Capacidad> pageRowsFetchSpec;

    @Mock
    private RowsFetchSpec<Capacidad> idsRowsFetchSpec;

    @Mock
    private FetchSpec<Map.Entry<Long, Long>> relationsRowsFetchSpec;

        @Mock
        private FetchSpec<Long> orphanTechnologiesRowsFetchSpec;

                @Mock
                private FetchSpec<Long> sharedTechnologiesRowsFetchSpec;

    @Test
    void debeRetornarBadRequestCuandoLaPaginaEsInvalida() {
        // Given
        CapacidadReaderAdapter capacidadReaderAdapter = new CapacidadReaderAdapter(databaseClient);

        // When
        Mono<CapacidadPageResult> resultMono = capacidadReaderAdapter.findPage(-1, 10, SORT_BY_NOMBRE, SORT_ASC);

        // Then
        StepVerifier.create(resultMono)
                .expectErrorSatisfies(error -> {
                    assertThat(error).isInstanceOf(BusinessException.class);
                    BusinessException businessException = (BusinessException) error;
                    assertThat(businessException.getTechnicalMessage()).isEqualTo(TechnicalMessage.INVALID_PARAMETERS);
                })
                .verify();

        verifyNoInteractions(databaseClient);
    }

    @Test
    void debeRetornarPaginaEnriquecidaCuandoHayCapacidadesYRelaciones() {
        // Given
        CapacidadReaderAdapter capacidadReaderAdapter = new CapacidadReaderAdapter(databaseClient);
        AtomicReference<Long> totalElementsRef = new AtomicReference<>();
        AtomicReference<List<Capacidad>> pageCapacidadesRef = new AtomicReference<>();
        AtomicReference<List<Map.Entry<Long, Long>>> relationsRef = new AtomicReference<>();

        when(databaseClient.sql(COUNT_SQL)).thenReturn(countExecuteSpec);
                when(countExecuteSpec.map(any(BiFunction.class))).thenAnswer(invocation -> {
            @SuppressWarnings("unchecked")
            BiFunction<Row, RowMetadata, Long> mapper = invocation.getArgument(0);
            Row countRow = mock(Row.class);
            RowMetadata countMetadata = mock(RowMetadata.class);
                        when(countRow.get(COLUMN_TOTAL, Long.class)).thenReturn(2L);
            totalElementsRef.set(mapper.apply(countRow, countMetadata));
            return countRowsFetchSpec;
        });
        when(countRowsFetchSpec.one()).thenAnswer(invocation -> Mono.just(totalElementsRef.get()));

        when(databaseClient.sql(PAGE_SQL_BY_TECNOLOGIAS_DESC)).thenReturn(pageExecuteSpec);
        when(pageExecuteSpec.bind(LIMIT_PARAM, 10)).thenReturn(pageExecuteSpec);
        when(pageExecuteSpec.bind(OFFSET_PARAM, 0L)).thenReturn(pageExecuteSpec);
        when(pageExecuteSpec.map(any(BiFunction.class))).thenAnswer(invocation -> {
            @SuppressWarnings("unchecked")
            BiFunction<Row, RowMetadata, Capacidad> mapper = invocation.getArgument(0);

            Row rowOne = mock(Row.class);
            RowMetadata metadataOne = mock(RowMetadata.class);
            when(rowOne.get(COLUMN_ID, Long.class)).thenReturn(10L);
            when(rowOne.get(COLUMN_NOMBRE, String.class)).thenReturn(SAMPLE_CAPACIDAD_JAVA);
            when(rowOne.get(COLUMN_DESCRIPCION, String.class)).thenReturn(SAMPLE_GESTIONA_APIS_REACTIVAS);

            Row rowTwo = mock(Row.class);
            RowMetadata metadataTwo = mock(RowMetadata.class);
            when(rowTwo.get(COLUMN_ID, Long.class)).thenReturn(11L);
            when(rowTwo.get(COLUMN_NOMBRE, String.class)).thenReturn(SAMPLE_CAPACIDAD_SQL);
            when(rowTwo.get(COLUMN_DESCRIPCION, String.class)).thenReturn(SAMPLE_CONSULTA_BASES_DE_DATOS);

            pageCapacidadesRef.set(List.of(
                    mapper.apply(rowOne, metadataOne),
                    mapper.apply(rowTwo, metadataTwo)
            ));
            return pageRowsFetchSpec;
        });
        when(pageRowsFetchSpec.all()).thenAnswer(invocation -> Flux.fromIterable(pageCapacidadesRef.get()));

        when(databaseClient.sql(RELATIONS_QUERY_FOR_PAGE)).thenReturn(relationsExecuteSpec);
        when(relationsExecuteSpec.bind("id_10", 10L)).thenReturn(relationsExecuteSpec);
        when(relationsExecuteSpec.bind("id_11", 11L)).thenReturn(relationsExecuteSpec);
        when(relationsExecuteSpec.map(any(BiFunction.class))).thenAnswer(invocation -> {
            @SuppressWarnings("unchecked")
            BiFunction<Row, RowMetadata, Map.Entry<Long, Long>> mapper = invocation.getArgument(0);

            Row relationRowOne = mock(Row.class);
            RowMetadata relationMetadataOne = mock(RowMetadata.class);
            when(relationRowOne.get(COLUMN_CAPACIDAD_ID, Long.class)).thenReturn(10L);
            when(relationRowOne.get(COLUMN_TECNOLOGIA_ID, Long.class)).thenReturn(100L);

            Row relationRowTwo = mock(Row.class);
            RowMetadata relationMetadataTwo = mock(RowMetadata.class);
            when(relationRowTwo.get(COLUMN_CAPACIDAD_ID, Long.class)).thenReturn(10L);
            when(relationRowTwo.get(COLUMN_TECNOLOGIA_ID, Long.class)).thenReturn(101L);

            Row relationRowThree = mock(Row.class);
            RowMetadata relationMetadataThree = mock(RowMetadata.class);
            when(relationRowThree.get(COLUMN_CAPACIDAD_ID, Long.class)).thenReturn(11L);
            when(relationRowThree.get(COLUMN_TECNOLOGIA_ID, Long.class)).thenReturn(102L);

            relationsRef.set(List.of(
                    mapper.apply(relationRowOne, relationMetadataOne),
                    mapper.apply(relationRowTwo, relationMetadataTwo),
                    mapper.apply(relationRowThree, relationMetadataThree)
            ));
            return relationsRowsFetchSpec;
        });
        when(relationsRowsFetchSpec.all()).thenAnswer(invocation -> Flux.fromIterable(relationsRef.get()));

        // When
        Mono<CapacidadPageResult> resultMono = capacidadReaderAdapter.findPage(0, 10, SORT_BY_TECNOLOGIAS, SORT_DESC);

        // Then
        StepVerifier.create(resultMono)
                .assertNext(result -> {
                    assertThat(result.page()).isEqualTo(0L);
                    assertThat(result.size()).isEqualTo(10L);
                    assertThat(result.totalElements()).isEqualTo(2L);
                    assertThat(result.totalPages()).isEqualTo(1L);
                    assertThat(result.content()).containsExactly(
                            new CapacidadResumen(
                                    10L,
                                    SAMPLE_CAPACIDAD_JAVA,
                                    SAMPLE_GESTIONA_APIS_REACTIVAS,
                                    2,
                                    List.of(new TechnologyInfo(100L, null), new TechnologyInfo(101L, null))
                            ),
                            new CapacidadResumen(
                                    11L,
                                    SAMPLE_CAPACIDAD_SQL,
                                    SAMPLE_CONSULTA_BASES_DE_DATOS,
                                    1,
                                    List.of(new TechnologyInfo(102L, null))
                            )
                    );
                })
                .verifyComplete();

        verify(databaseClient).sql(COUNT_SQL);
        verify(databaseClient).sql(PAGE_SQL_BY_TECNOLOGIAS_DESC);
        verify(databaseClient).sql(RELATIONS_QUERY_FOR_PAGE);
        verify(pageExecuteSpec).bind(LIMIT_PARAM, 10);
        verify(pageExecuteSpec).bind(OFFSET_PARAM, 0L);
        verify(relationsExecuteSpec).bind("id_10", 10L);
        verify(relationsExecuteSpec).bind("id_11", 11L);
    }

    @Test
    void debeRetornarPaginaVaciaYCruzarSinRelacionesCuandoNoHayResultados() {
        // Given
        CapacidadReaderAdapter capacidadReaderAdapter = new CapacidadReaderAdapter(databaseClient);
        AtomicReference<Long> totalElementsRef = new AtomicReference<>();

        when(databaseClient.sql(COUNT_SQL)).thenReturn(countExecuteSpec);
        when(countExecuteSpec.map(any(BiFunction.class))).thenAnswer(invocation -> {
            @SuppressWarnings("unchecked")
            BiFunction<Row, RowMetadata, Long> mapper = invocation.getArgument(0);
            Row countRow = mock(Row.class);
            RowMetadata countMetadata = mock(RowMetadata.class);
            when(countRow.get(COLUMN_TOTAL, Long.class)).thenReturn(5L);
            totalElementsRef.set(mapper.apply(countRow, countMetadata));
            return countRowsFetchSpec;
        });
        when(countRowsFetchSpec.one()).thenAnswer(invocation -> Mono.just(totalElementsRef.get()));

        when(databaseClient.sql(PAGE_SQL_BY_NOMBRE_ASC)).thenReturn(pageExecuteSpec);
        when(pageExecuteSpec.bind(LIMIT_PARAM, 10)).thenReturn(pageExecuteSpec);
        when(pageExecuteSpec.bind(OFFSET_PARAM, 0L)).thenReturn(pageExecuteSpec);
        when(pageExecuteSpec.map(any(BiFunction.class))).thenReturn(pageRowsFetchSpec);
        when(pageRowsFetchSpec.all()).thenReturn(Flux.empty());

        // When
        Mono<CapacidadPageResult> resultMono = capacidadReaderAdapter.findPage(0, 10, SORT_BY_NOMBRE, SORT_ASC);

        // Then
        StepVerifier.create(resultMono)
                .assertNext(result -> {
                    assertThat(result.page()).isEqualTo(0L);
                    assertThat(result.size()).isEqualTo(10L);
                    assertThat(result.totalElements()).isEqualTo(5L);
                    assertThat(result.totalPages()).isEqualTo(1L);
                    assertThat(result.content()).isEmpty();
                })
                .verifyComplete();

        verify(databaseClient).sql(COUNT_SQL);
        verify(databaseClient).sql(PAGE_SQL_BY_NOMBRE_ASC);
        verify(databaseClient, never()).sql("SELECT capacidad_id, tecnologia_id FROM capacidad_tecnologia WHERE capacidad_id IN (:id_1)");
        verify(pageExecuteSpec).bind(LIMIT_PARAM, 10);
        verify(pageExecuteSpec).bind(OFFSET_PARAM, 0L);
    }

    @Test
    void debeRetornarListaVaciaCuandoLosIdsSonNulos() {
        // Given
        CapacidadReaderAdapter capacidadReaderAdapter = new CapacidadReaderAdapter(databaseClient);

        // When
        Mono<List<Capacidad>> resultMono = capacidadReaderAdapter.findByIds(null);

        // Then
        StepVerifier.create(resultMono)
                .expectNext(List.of())
                .verifyComplete();

        verifyNoInteractions(databaseClient);
    }

    @Test
    void debeRetornarListaVaciaCuandoLosIdsEstanVacios() {
        // Given
        CapacidadReaderAdapter capacidadReaderAdapter = new CapacidadReaderAdapter(databaseClient);

        // When
        Mono<List<Capacidad>> resultMono = capacidadReaderAdapter.findByIds(List.of());

        // Then
        StepVerifier.create(resultMono)
                .expectNext(List.of())
                .verifyComplete();

        verifyNoInteractions(databaseClient);
    }

    @Test
    void debeRetornarCapacidadesEnElOrdenSolicitadoYEnriquecidasCuandoHayIdsDuplicadosYNulos() {
        // Given
        CapacidadReaderAdapter capacidadReaderAdapter = new CapacidadReaderAdapter(databaseClient);
        AtomicReference<List<Capacidad>> capacidadesByIdsRef = new AtomicReference<>();
        AtomicReference<List<Map.Entry<Long, Long>>> relationsRef = new AtomicReference<>();

        List<Long> capacidadIds = new java.util.ArrayList<>(List.of(3L, 1L, 3L, 2L));
        capacidadIds.add(1, null);

        when(databaseClient.sql(IDS_QUERY)).thenReturn(idsExecuteSpec);
        when(idsExecuteSpec.bind("id_3", 3L)).thenReturn(idsExecuteSpec);
        when(idsExecuteSpec.bind("id_1", 1L)).thenReturn(idsExecuteSpec);
        when(idsExecuteSpec.bind("id_2", 2L)).thenReturn(idsExecuteSpec);
        when(idsExecuteSpec.map(any(BiFunction.class))).thenAnswer(invocation -> {
            @SuppressWarnings("unchecked")
            BiFunction<Row, RowMetadata, Capacidad> mapper = invocation.getArgument(0);

            Row rowOne = mock(Row.class);
            RowMetadata metadataOne = mock(RowMetadata.class);
            when(rowOne.get(COLUMN_ID, Long.class)).thenReturn(1L);
            when(rowOne.get(COLUMN_NOMBRE, String.class)).thenReturn(SAMPLE_CAPACIDAD_SQL);
            when(rowOne.get(COLUMN_DESCRIPCION, String.class)).thenReturn(SAMPLE_CONSULTA_BASES_DE_DATOS);

            Row rowTwo = mock(Row.class);
            RowMetadata metadataTwo = mock(RowMetadata.class);
            when(rowTwo.get(COLUMN_ID, Long.class)).thenReturn(2L);
            when(rowTwo.get(COLUMN_NOMBRE, String.class)).thenReturn(SAMPLE_CAPACIDAD_REACTIVA);
            when(rowTwo.get(COLUMN_DESCRIPCION, String.class)).thenReturn(SAMPLE_PROCESA_FLUJOS);

            Row rowThree = mock(Row.class);
            RowMetadata metadataThree = mock(RowMetadata.class);
            when(rowThree.get(COLUMN_ID, Long.class)).thenReturn(3L);
            when(rowThree.get(COLUMN_NOMBRE, String.class)).thenReturn(SAMPLE_CAPACIDAD_JAVA);
            when(rowThree.get(COLUMN_DESCRIPCION, String.class)).thenReturn(SAMPLE_GESTIONA_APIS);

            capacidadesByIdsRef.set(List.of(
                    mapper.apply(rowOne, metadataOne),
                    mapper.apply(rowTwo, metadataTwo),
                    mapper.apply(rowThree, metadataThree)
            ));
            return idsRowsFetchSpec;
        });
        when(idsRowsFetchSpec.all()).thenAnswer(invocation -> Flux.fromIterable(capacidadesByIdsRef.get()));

        when(databaseClient.sql(RELATIONS_QUERY_FOR_IDS)).thenReturn(relationsExecuteSpec);
        when(relationsExecuteSpec.bind("id_1", 1L)).thenReturn(relationsExecuteSpec);
        when(relationsExecuteSpec.bind("id_2", 2L)).thenReturn(relationsExecuteSpec);
        when(relationsExecuteSpec.bind("id_3", 3L)).thenReturn(relationsExecuteSpec);
        when(relationsExecuteSpec.map(any(BiFunction.class))).thenAnswer(invocation -> {
            @SuppressWarnings("unchecked")
            BiFunction<Row, RowMetadata, Map.Entry<Long, Long>> mapper = invocation.getArgument(0);

            Row relationRowOne = mock(Row.class);
            RowMetadata relationMetadataOne = mock(RowMetadata.class);
            when(relationRowOne.get(COLUMN_CAPACIDAD_ID, Long.class)).thenReturn(1L);
            when(relationRowOne.get(COLUMN_TECNOLOGIA_ID, Long.class)).thenReturn(10L);

            Row relationRowTwo = mock(Row.class);
            RowMetadata relationMetadataTwo = mock(RowMetadata.class);
            when(relationRowTwo.get(COLUMN_CAPACIDAD_ID, Long.class)).thenReturn(1L);
            when(relationRowTwo.get(COLUMN_TECNOLOGIA_ID, Long.class)).thenReturn(11L);

            Row relationRowThree = mock(Row.class);
            RowMetadata relationMetadataThree = mock(RowMetadata.class);
            when(relationRowThree.get(COLUMN_CAPACIDAD_ID, Long.class)).thenReturn(3L);
            when(relationRowThree.get(COLUMN_TECNOLOGIA_ID, Long.class)).thenReturn(30L);

            relationsRef.set(List.of(
                    mapper.apply(relationRowOne, relationMetadataOne),
                    mapper.apply(relationRowTwo, relationMetadataTwo),
                    mapper.apply(relationRowThree, relationMetadataThree)
            ));
            return relationsRowsFetchSpec;
        });
        when(relationsRowsFetchSpec.all()).thenAnswer(invocation -> Flux.fromIterable(relationsRef.get()));

        // When
        Mono<List<Capacidad>> resultMono = capacidadReaderAdapter.findByIds(capacidadIds);

        // Then
        StepVerifier.create(resultMono)
                .assertNext(result -> assertThat(result).containsExactly(
                        new Capacidad(
                                3L,
                                SAMPLE_CAPACIDAD_JAVA,
                                SAMPLE_GESTIONA_APIS,
                                List.of(30L)
                        ),
                        new Capacidad(
                                1L,
                                SAMPLE_CAPACIDAD_SQL,
                                SAMPLE_CONSULTA_BASES_DE_DATOS,
                                List.of(10L, 11L)
                        ),
                        new Capacidad(
                                2L,
                                SAMPLE_CAPACIDAD_REACTIVA,
                                SAMPLE_PROCESA_FLUJOS,
                                List.of()
                        )
                ))
                .verifyComplete();

        verify(databaseClient).sql(IDS_QUERY);
        verify(databaseClient).sql(RELATIONS_QUERY_FOR_IDS);
        verify(idsExecuteSpec).bind("id_3", 3L);
        verify(idsExecuteSpec).bind("id_1", 1L);
        verify(idsExecuteSpec).bind("id_2", 2L);
        verify(relationsExecuteSpec).bind("id_1", 1L);
        verify(relationsExecuteSpec).bind("id_2", 2L);
        verify(relationsExecuteSpec).bind("id_3", 3L);
    }

        @Test
        void debeRetornarTecnologiasCompartidasCuandoLasCapacidadesTienenReferenciasExternas() {
                // Given
                CapacidadReaderAdapter capacidadReaderAdapter = new CapacidadReaderAdapter(databaseClient);
                AtomicReference<List<Long>> sharedTechnologyIdsRef = new AtomicReference<>();

                List<Long> capacidadIds = List.of(1L, 2L);
                when(databaseClient.sql(SHARED_TECHNOLOGIES_QUERY)).thenReturn(idsExecuteSpec);
                when(idsExecuteSpec.bind("id_1", 1L)).thenReturn(idsExecuteSpec);
                when(idsExecuteSpec.bind("id_2", 2L)).thenReturn(idsExecuteSpec);
                when(idsExecuteSpec.map(any(BiFunction.class))).thenAnswer(invocation -> {
                        @SuppressWarnings("unchecked")
                        BiFunction<Row, RowMetadata, Long> mapper = invocation.getArgument(0);

                        Row rowOne = mock(Row.class);
                        RowMetadata metadataOne = mock(RowMetadata.class);
                        when(rowOne.get(COLUMN_TECNOLOGIA_ID, Long.class)).thenReturn(36L);

                        Row rowTwo = mock(Row.class);
                        RowMetadata metadataTwo = mock(RowMetadata.class);
                        when(rowTwo.get(COLUMN_TECNOLOGIA_ID, Long.class)).thenReturn(44L);

                        sharedTechnologyIdsRef.set(List.of(
                                        mapper.apply(rowOne, metadataOne),
                                        mapper.apply(rowTwo, metadataTwo)
                        ));
                        return sharedTechnologiesRowsFetchSpec;
                });
                when(sharedTechnologiesRowsFetchSpec.all()).thenAnswer(invocation -> Flux.fromIterable(sharedTechnologyIdsRef.get()));

                // When
                Mono<List<Long>> resultMono = capacidadReaderAdapter.findSharedTechnologyIdsByCapacidadIds(capacidadIds);

                // Then
                StepVerifier.create(resultMono)
                                .assertNext(result -> assertThat(result).containsExactly(36L, 44L))
                                .verifyComplete();

                verify(databaseClient).sql(SHARED_TECHNOLOGIES_QUERY);
                verify(idsExecuteSpec).bind("id_1", 1L);
                verify(idsExecuteSpec).bind("id_2", 2L);
        }

        @Test
        void debeRetornarTecnologiasHuerfanasCuandoLasCapacidadesSeVanAEliminar() {
                // Given
                CapacidadReaderAdapter capacidadReaderAdapter = new CapacidadReaderAdapter(databaseClient);
                AtomicReference<List<Long>> orphanTechnologyIdsRef = new AtomicReference<>();

                List<Long> capacidadIds = List.of(1L, 2L);
                when(databaseClient.sql(ORPHAN_TECHNOLOGIES_QUERY)).thenReturn(idsExecuteSpec);
                when(idsExecuteSpec.bind("id_1", 1L)).thenReturn(idsExecuteSpec);
                when(idsExecuteSpec.bind("id_2", 2L)).thenReturn(idsExecuteSpec);
                when(idsExecuteSpec.map(any(BiFunction.class))).thenAnswer(invocation -> {
                        @SuppressWarnings("unchecked")
                        BiFunction<Row, RowMetadata, Long> mapper = invocation.getArgument(0);

                        Row rowOne = mock(Row.class);
                        RowMetadata metadataOne = mock(RowMetadata.class);
                            when(rowOne.get(COLUMN_TECNOLOGIA_ID, Long.class)).thenReturn(10L);

                        Row rowTwo = mock(Row.class);
                        RowMetadata metadataTwo = mock(RowMetadata.class);
                            when(rowTwo.get(COLUMN_TECNOLOGIA_ID, Long.class)).thenReturn(12L);

                        orphanTechnologyIdsRef.set(List.of(
                                        mapper.apply(rowOne, metadataOne),
                                        mapper.apply(rowTwo, metadataTwo)
                        ));
                        return orphanTechnologiesRowsFetchSpec;
                });
                when(orphanTechnologiesRowsFetchSpec.all()).thenAnswer(invocation -> Flux.fromIterable(orphanTechnologyIdsRef.get()));

                // When
                Mono<List<Long>> resultMono = capacidadReaderAdapter.findOrphanTechnologyIdsByCapacidadIds(capacidadIds);

                // Then
                StepVerifier.create(resultMono)
                                .assertNext(result -> assertThat(result).containsExactly(10L, 12L))
                                .verifyComplete();

                verify(databaseClient).sql(ORPHAN_TECHNOLOGIES_QUERY);
                verify(idsExecuteSpec).bind("id_1", 1L);
                verify(idsExecuteSpec).bind("id_2", 2L);
        }
}