package com.example.resilient_api.domain.usecase;

import com.example.resilient_api.domain.enums.TechnicalMessage;
import com.example.resilient_api.domain.exceptions.BusinessException;
import com.example.resilient_api.domain.model.Capacidad;
import com.example.resilient_api.domain.model.CapacidadResumen;
import com.example.resilient_api.domain.model.TechnologyInfo;
import com.example.resilient_api.domain.spi.CapacidadReaderPort;
import com.example.resilient_api.domain.spi.TechnologyValidatorGateway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ListCapacidadesByIdsUseCaseTest {

    private static final List<Long> CAPACIDAD_IDS_VALIDAS = List.of(1L, 2L, 3L);
    private static final List<Long> CAPACIDAD_IDS_DUPLICADAS = List.of(1L, 2L, 2L, 3L);

    @Mock
    private CapacidadReaderPort capacidadReaderPort;

    @Mock
    private TechnologyValidatorGateway technologyValidatorGateway;

    @InjectMocks
    private ListCapacidadesByIdsUseCase listCapacidadesByIdsUseCase;

    private List<Capacidad> capacidades;

    @BeforeEach
    void setUp() {
        capacidades = List.of(
                new Capacidad(10L, "Capacidad Java", "Gestiona APIs reactivas", List.of(1L, 2L)),
                new Capacidad(11L, "Capacidad SQL", "Consulta bases de datos", List.of(2L, 3L))
        );
    }

    @Test
    void debeRetornarBadRequestCuandoLaListaDeIdsEsNula() {
        // Given
        List<Long> capacidadIds = null;

        // When
        Mono<List<CapacidadResumen>> resultMono = listCapacidadesByIdsUseCase.listCapacidadesByIds(capacidadIds);

        // Then
        StepVerifier.create(resultMono)
                .expectErrorSatisfies(error -> {
                    assertThat(error).isInstanceOf(BusinessException.class);
                    BusinessException businessException = (BusinessException) error;
                    assertThat(businessException.getTechnicalMessage()).isEqualTo(TechnicalMessage.CAPACITY_IDS_REQUIRED);
                })
                .verify();

        verifyNoInteractions(capacidadReaderPort, technologyValidatorGateway);
    }

    @Test
    void debeRetornarBadRequestCuandoLaListaDeIdsEstaVacia() {
        // Given
        List<Long> capacidadIds = List.of();

        // When
        Mono<List<CapacidadResumen>> resultMono = listCapacidadesByIdsUseCase.listCapacidadesByIds(capacidadIds);

        // Then
        StepVerifier.create(resultMono)
                .expectErrorSatisfies(error -> {
                    assertThat(error).isInstanceOf(BusinessException.class);
                    BusinessException businessException = (BusinessException) error;
                    assertThat(businessException.getTechnicalMessage()).isEqualTo(TechnicalMessage.CAPACITY_IDS_REQUIRED);
                })
                .verify();

        verifyNoInteractions(capacidadReaderPort, technologyValidatorGateway);
    }

    @Test
    void debeRetornarBadRequestCuandoLaListaContieneIdsNulos() {
        // Given
        List<Long> capacidadIds = new java.util.ArrayList<>(List.of(1L, 3L));
        capacidadIds.add(1, null);

        // When
        Mono<List<CapacidadResumen>> resultMono = listCapacidadesByIdsUseCase.listCapacidadesByIds(capacidadIds);

        // Then
        StepVerifier.create(resultMono)
                .expectErrorSatisfies(error -> {
                    assertThat(error).isInstanceOf(BusinessException.class);
                    BusinessException businessException = (BusinessException) error;
                    assertThat(businessException.getTechnicalMessage()).isEqualTo(TechnicalMessage.CAPACITY_IDS_REQUIRED);
                })
                .verify();

        verifyNoInteractions(capacidadReaderPort, technologyValidatorGateway);
    }

    @Test
    void debeConsultarCapacidadesConIdsNormalizadosCuandoExistenIdsDuplicados() {
        // Given
        when(capacidadReaderPort.findByIds(CAPACIDAD_IDS_VALIDAS)).thenReturn(Mono.just(capacidades));
        when(technologyValidatorGateway.validateTechnologies(List.of(1L, 2L, 3L))).thenReturn(
                Mono.just(List.of(
                        new TechnologyInfo(1L, "Java"),
                        new TechnologyInfo(2L, "SQL"),
                        new TechnologyInfo(3L, "Spring")
                ))
        );

        // When
        Mono<List<CapacidadResumen>> resultMono = listCapacidadesByIdsUseCase.listCapacidadesByIds(CAPACIDAD_IDS_DUPLICADAS);

        // Then
        StepVerifier.create(resultMono)
                .assertNext(result -> {
                    assertThat(result).hasSize(2);
                    assertThat(result.get(0).id()).isEqualTo(10L);
                    assertThat(result.get(0).nombre()).isEqualTo("Capacidad Java");
                    assertThat(result.get(0).descripcion()).isEqualTo("Gestiona APIs reactivas");
                    assertThat(result.get(0).cantidadTecnologias()).isEqualTo(2);
                    assertThat(result.get(0).tecnologias()).containsExactly(
                            new TechnologyInfo(1L, "Java"),
                            new TechnologyInfo(2L, "SQL")
                    );
                    assertThat(result.get(1).id()).isEqualTo(11L);
                    assertThat(result.get(1).cantidadTecnologias()).isEqualTo(2);
                    assertThat(result.get(1).tecnologias()).containsExactly(
                            new TechnologyInfo(2L, "SQL"),
                            new TechnologyInfo(3L, "Spring")
                    );
                })
                .verifyComplete();

        verify(capacidadReaderPort).findByIds(CAPACIDAD_IDS_VALIDAS);
        verify(technologyValidatorGateway).validateTechnologies(List.of(1L, 2L, 3L));
    }

    @Test
    void debeRetornarResumenesConTecnologiasVaciasCuandoLasCapacidadesNoTienenTecnologias() {
        // Given
        List<Capacidad> capacidadesSinTecnologias = List.of(
                new Capacidad(20L, "Capacidad Vacia", "Sin tecnologias", List.of())
        );
        when(capacidadReaderPort.findByIds(CAPACIDAD_IDS_VALIDAS)).thenReturn(Mono.just(capacidadesSinTecnologias));

        // When
        Mono<List<CapacidadResumen>> resultMono = listCapacidadesByIdsUseCase.listCapacidadesByIds(CAPACIDAD_IDS_VALIDAS);

        // Then
        StepVerifier.create(resultMono)
                .assertNext(result -> {
                    assertThat(result).hasSize(1);
                    assertThat(result.get(0).id()).isEqualTo(20L);
                    assertThat(result.get(0).nombre()).isEqualTo("Capacidad Vacia");
                    assertThat(result.get(0).cantidadTecnologias()).isEqualTo(0);
                    assertThat(result.get(0).tecnologias()).isEmpty();
                })
                .verifyComplete();

        verify(capacidadReaderPort).findByIds(CAPACIDAD_IDS_VALIDAS);
        verify(technologyValidatorGateway, never()).validateTechnologies(CAPACIDAD_IDS_VALIDAS);
    }

    @Test
    void debeRetornarBadRequestCuandoElServicioRemotoNoEncuentraTodasLasTecnologias() {
        // Given
        when(capacidadReaderPort.findByIds(CAPACIDAD_IDS_VALIDAS)).thenReturn(Mono.just(capacidades));
        when(technologyValidatorGateway.validateTechnologies(List.of(1L, 2L, 3L)))
                .thenReturn(Mono.just(List.of(new TechnologyInfo(1L, "Java"), new TechnologyInfo(2L, "SQL"))));

        // When
        Mono<List<CapacidadResumen>> resultMono = listCapacidadesByIdsUseCase.listCapacidadesByIds(CAPACIDAD_IDS_VALIDAS);

        // Then
        StepVerifier.create(resultMono)
                .expectErrorSatisfies(error -> {
                    assertThat(error).isInstanceOf(BusinessException.class);
                    BusinessException businessException = (BusinessException) error;
                    assertThat(businessException.getTechnicalMessage()).isEqualTo(TechnicalMessage.CAPACITY_TECHNOLOGIES_NOT_FOUND);
                })
                .verify();

        verify(capacidadReaderPort).findByIds(CAPACIDAD_IDS_VALIDAS);
        verify(technologyValidatorGateway).validateTechnologies(List.of(1L, 2L, 3L));
    }
}