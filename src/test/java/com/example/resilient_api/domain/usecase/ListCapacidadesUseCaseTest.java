package com.example.resilient_api.domain.usecase;

import com.example.resilient_api.domain.model.CapacidadPageResult;
import com.example.resilient_api.domain.model.CapacidadResumen;
import com.example.resilient_api.domain.model.TechnologyInfo;
import com.example.resilient_api.domain.spi.CapacidadReaderPort;
import com.example.resilient_api.domain.spi.TechnologyValidatorGateway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ListCapacidadesUseCaseTest {

        private static final String SORT_BY_NOMBRE = "nombre";
        private static final String SORT_BY_CANTIDAD_TECNOLOGIAS = "cantidadTecnologias";
        private static final String SORT_ASC = "asc";
        private static final String SORT_DESC = "desc";

    @Mock
    private CapacidadReaderPort capacidadReaderPort;

    @Mock
    private TechnologyValidatorGateway technologyValidatorGateway;

    @InjectMocks
    private ListCapacidadesUseCase listCapacidadesUseCase;

    @Test
    void debeEnriquecerLasCapacidadesConLosNombresDeTecnologiasCuandoLaPaginaContieneTecnologias() {
        // Given
        CapacidadPageResult pageResult = new CapacidadPageResult(
                List.of(
                        new CapacidadResumen(
                                10L,
                                "Capacidad Java",
                                "Gestiona APIs reactivas",
                                2,
                                List.of(new TechnologyInfo(1L, null), new TechnologyInfo(2L, null))
                        ),
                        new CapacidadResumen(
                                11L,
                                "Capacidad SQL",
                                "Consulta bases de datos",
                                2,
                                List.of(new TechnologyInfo(2L, null), new TechnologyInfo(3L, null))
                        )
                ),
                0L,
                10L,
                2L,
                1L
        );
        List<TechnologyInfo> technologies = List.of(
                new TechnologyInfo(1L, "Java"),
                new TechnologyInfo(2L, "SQL"),
                new TechnologyInfo(3L, "Spring")
        );
        when(capacidadReaderPort.findPage(0, 10, SORT_BY_NOMBRE, SORT_ASC)).thenReturn(Mono.just(pageResult));
        when(technologyValidatorGateway.validateTechnologies(List.of(1L, 2L, 3L))).thenReturn(Mono.just(technologies));

        // When
        Mono<CapacidadPageResult> resultMono = listCapacidadesUseCase.listCapacidades(0L, 10L, SORT_BY_NOMBRE, SORT_ASC);

        // Then
        StepVerifier.create(resultMono)
                .assertNext(result -> {
                    assertThat(result.page()).isEqualTo(0L);
                    assertThat(result.size()).isEqualTo(10L);
                    assertThat(result.totalElements()).isEqualTo(2L);
                    assertThat(result.totalPages()).isEqualTo(1L);
                    assertThat(result.content()).hasSize(2);

                    assertThat(result.content().get(0).id()).isEqualTo(10L);
                    assertThat(result.content().get(0).nombre()).isEqualTo("Capacidad Java");
                    assertThat(result.content().get(0).descripcion()).isEqualTo("Gestiona APIs reactivas");
                    assertThat(result.content().get(0).cantidadTecnologias()).isEqualTo(2);
                    assertThat(result.content().get(0).tecnologias()).containsExactly(
                            new TechnologyInfo(1L, "Java"),
                            new TechnologyInfo(2L, "SQL")
                    );

                    assertThat(result.content().get(1).id()).isEqualTo(11L);
                    assertThat(result.content().get(1).nombre()).isEqualTo("Capacidad SQL");
                    assertThat(result.content().get(1).descripcion()).isEqualTo("Consulta bases de datos");
                    assertThat(result.content().get(1).cantidadTecnologias()).isEqualTo(2);
                    assertThat(result.content().get(1).tecnologias()).containsExactly(
                            new TechnologyInfo(2L, "SQL"),
                            new TechnologyInfo(3L, "Spring")
                    );
                })
                .verifyComplete();

        verify(capacidadReaderPort).findPage(0, 10, SORT_BY_NOMBRE, SORT_ASC);
        verify(technologyValidatorGateway).validateTechnologies(List.of(1L, 2L, 3L));
    }

    @Test
    void debeRetornarCapacidadesSinTecnologiasCuandoLaPaginaNoTieneIdsAsociados() {
        // Given
        CapacidadPageResult pageResult = new CapacidadPageResult(
                List.of(
                        new CapacidadResumen(20L, "Capacidad Vacia", "Sin tecnologias", 0, List.of()),
                        new CapacidadResumen(21L, "Capacidad Basica", "Otra capacidad", 0, List.of())
                ),
                1L,
                5L,
                2L,
                1L
        );
        when(capacidadReaderPort.findPage(1, 5, SORT_BY_CANTIDAD_TECNOLOGIAS, SORT_DESC)).thenReturn(Mono.just(pageResult));

        // When
        Mono<CapacidadPageResult> resultMono = listCapacidadesUseCase.listCapacidades(1L, 5L, SORT_BY_CANTIDAD_TECNOLOGIAS, SORT_DESC);

        // Then
        StepVerifier.create(resultMono)
                .assertNext(result -> {
                    assertThat(result.page()).isEqualTo(1L);
                    assertThat(result.size()).isEqualTo(5L);
                    assertThat(result.totalElements()).isEqualTo(2L);
                    assertThat(result.totalPages()).isEqualTo(1L);
                    assertThat(result.content()).hasSize(2);
                    assertThat(result.content().get(0).tecnologias()).isEmpty();
                    assertThat(result.content().get(0).cantidadTecnologias()).isEqualTo(0);
                    assertThat(result.content().get(1).tecnologias()).isEmpty();
                    assertThat(result.content().get(1).cantidadTecnologias()).isEqualTo(0);
                })
                .verifyComplete();

        verify(capacidadReaderPort).findPage(1, 5, SORT_BY_CANTIDAD_TECNOLOGIAS, SORT_DESC);
        verifyNoInteractions(technologyValidatorGateway);
    }

    @Test
    void debePropagarElErrorCuandoFallaLaValidacionDeTecnologias() {
        // Given
        CapacidadPageResult pageResult = new CapacidadPageResult(
                List.of(
                        new CapacidadResumen(
                                30L,
                                "Capacidad Integracion",
                                "Usa tecnologias externas",
                                2,
                                List.of(new TechnologyInfo(5L, null), new TechnologyInfo(6L, null))
                        )
                ),
                0L,
                20L,
                1L,
                1L
        );
        RuntimeException expectedError = new RuntimeException("validation failed");
        when(capacidadReaderPort.findPage(0, 20, SORT_BY_NOMBRE, SORT_ASC)).thenReturn(Mono.just(pageResult));
        when(technologyValidatorGateway.validateTechnologies(List.of(5L, 6L))).thenReturn(Mono.error(expectedError));

        // When
        Mono<CapacidadPageResult> resultMono = listCapacidadesUseCase.listCapacidades(0L, 20L, SORT_BY_NOMBRE, SORT_ASC);

        // Then
        StepVerifier.create(resultMono)
                .expectErrorSatisfies(error -> assertThat(error).isSameAs(expectedError))
                .verify();

                verify(capacidadReaderPort).findPage(0, 20, SORT_BY_NOMBRE, SORT_ASC);
        verify(technologyValidatorGateway).validateTechnologies(List.of(5L, 6L));
    }
}