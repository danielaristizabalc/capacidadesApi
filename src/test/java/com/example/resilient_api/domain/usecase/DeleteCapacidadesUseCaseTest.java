package com.example.resilient_api.domain.usecase;

import com.example.resilient_api.domain.enums.TechnicalMessage;
import com.example.resilient_api.domain.exceptions.BusinessException;
import com.example.resilient_api.domain.model.Capacidad;
import com.example.resilient_api.domain.spi.CapacidadReaderPort;
import com.example.resilient_api.domain.spi.CapacidadWriterPort;
import com.example.resilient_api.domain.spi.TechnologyDeletionGateway;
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
class DeleteCapacidadesUseCaseTest {

    private static final String CAPACIDAD_1_NOMBRE = "Cap 1";
    private static final String CAPACIDAD_1_DESCRIPCION = "Desc 1";
    private static final String CAPACIDAD_2_NOMBRE = "Cap 2";
    private static final String CAPACIDAD_2_DESCRIPCION = "Desc 2";

    @Mock
    private CapacidadReaderPort capacidadReaderPort;

    @Mock
    private CapacidadWriterPort capacidadWriterPort;

    @Mock
    private TechnologyDeletionGateway technologyDeletionGateway;

    @InjectMocks
    private DeleteCapacidadesUseCase deleteCapacidadesUseCase;

    @Test
    void debeEliminarSoloCapacidadesCuandoNoHayTecnologiasHuerfanas() {
        // Given
        List<Long> capacidadIds = List.of(1L, 2L);
        List<Capacidad> capacidades = List.of(
            new Capacidad(1L, CAPACIDAD_1_NOMBRE, CAPACIDAD_1_DESCRIPCION, List.of(10L, 11L)),
            new Capacidad(2L, CAPACIDAD_2_NOMBRE, CAPACIDAD_2_DESCRIPCION, List.of(11L, 12L))
        );

        when(capacidadReaderPort.findByIds(capacidadIds)).thenReturn(Mono.just(capacidades));
        when(capacidadReaderPort.findSharedTechnologyIdsByCapacidadIds(capacidadIds)).thenReturn(Mono.just(List.of()));
        when(capacidadReaderPort.findOrphanTechnologyIdsByCapacidadIds(capacidadIds)).thenReturn(Mono.just(List.of()));
        when(capacidadWriterPort.deleteByIds(capacidadIds)).thenReturn(Mono.empty());

        // When
        Mono<Void> resultMono = deleteCapacidadesUseCase.deleteCapacidades(capacidadIds);

        // Then
        StepVerifier.create(resultMono)
                .verifyComplete();

        verify(capacidadReaderPort).findByIds(capacidadIds);
        verify(capacidadReaderPort).findSharedTechnologyIdsByCapacidadIds(capacidadIds);
        verify(capacidadReaderPort).findOrphanTechnologyIdsByCapacidadIds(capacidadIds);
        verify(capacidadWriterPort).deleteByIds(capacidadIds);
        verifyNoInteractions(technologyDeletionGateway);
    }

    @Test
    void debeEliminarTecnologiasYCapacidadesCuandoExistenTecnologiasHuerfanas() {
        // Given
        List<Long> capacidadIds = List.of(1L, 2L);
        List<Capacidad> capacidades = List.of(
            new Capacidad(1L, CAPACIDAD_1_NOMBRE, CAPACIDAD_1_DESCRIPCION, List.of(10L, 11L)),
            new Capacidad(2L, CAPACIDAD_2_NOMBRE, CAPACIDAD_2_DESCRIPCION, List.of(11L, 12L))
        );

        when(capacidadReaderPort.findByIds(capacidadIds)).thenReturn(Mono.just(capacidades));
        when(capacidadReaderPort.findSharedTechnologyIdsByCapacidadIds(capacidadIds)).thenReturn(Mono.just(List.of()));
        when(capacidadReaderPort.findOrphanTechnologyIdsByCapacidadIds(capacidadIds)).thenReturn(Mono.just(List.of(10L, 12L)));
        when(technologyDeletionGateway.deleteTechnologies(List.of(10L, 12L))).thenReturn(Mono.empty());
        when(capacidadWriterPort.deleteByIds(capacidadIds)).thenReturn(Mono.empty());

        // When
        Mono<Void> resultMono = deleteCapacidadesUseCase.deleteCapacidades(capacidadIds);

        // Then
        StepVerifier.create(resultMono)
                .verifyComplete();

        verify(capacidadReaderPort).findByIds(capacidadIds);
        verify(capacidadReaderPort).findSharedTechnologyIdsByCapacidadIds(capacidadIds);
        verify(capacidadReaderPort).findOrphanTechnologyIdsByCapacidadIds(capacidadIds);
        verify(technologyDeletionGateway).deleteTechnologies(List.of(10L, 12L));
        verify(capacidadWriterPort).deleteByIds(capacidadIds);
    }

    @Test
    void debeBloquearElBorradoCuandoExistenTecnologiasCompartidasConOtrasCapacidades() {
        // Given
        List<Long> capacidadIds = List.of(1L, 2L);
        List<Capacidad> capacidades = List.of(
            new Capacidad(1L, CAPACIDAD_1_NOMBRE, CAPACIDAD_1_DESCRIPCION, List.of(10L, 11L)),
            new Capacidad(2L, CAPACIDAD_2_NOMBRE, CAPACIDAD_2_DESCRIPCION, List.of(11L, 12L))
        );

        when(capacidadReaderPort.findByIds(capacidadIds)).thenReturn(Mono.just(capacidades));
        when(capacidadReaderPort.findSharedTechnologyIdsByCapacidadIds(capacidadIds)).thenReturn(Mono.just(List.of(11L)));

        // When
        Mono<Void> resultMono = deleteCapacidadesUseCase.deleteCapacidades(capacidadIds);

        // Then
        StepVerifier.create(resultMono)
                .expectErrorSatisfies(error -> {
                    assertThat(error).isInstanceOf(BusinessException.class);
                    BusinessException businessException = (BusinessException) error;
                    assertThat(businessException.getTechnicalMessage()).isEqualTo(TechnicalMessage.CAPACITY_DELETE_SHARED_TECHNOLOGIES);
                })
                .verify();

        verify(capacidadReaderPort).findByIds(capacidadIds);
        verify(capacidadReaderPort).findSharedTechnologyIdsByCapacidadIds(capacidadIds);
        verifyNoInteractions(capacidadWriterPort, technologyDeletionGateway);
    }

    @Test
    void debeRetornarBadRequestCuandoNoSeEnviaListaDeCapacidades() {
        // When
        Mono<Void> resultMono = deleteCapacidadesUseCase.deleteCapacidades(null);

        // Then
        StepVerifier.create(resultMono)
                .expectErrorSatisfies(error -> {
                    assertThat(error).isInstanceOf(BusinessException.class);
                    BusinessException businessException = (BusinessException) error;
                    assertThat(businessException.getTechnicalMessage()).isEqualTo(TechnicalMessage.CAPACITY_DELETE_IDS_REQUIRED);
                })
                .verify();

        verifyNoInteractions(capacidadReaderPort, capacidadWriterPort, technologyDeletionGateway);
    }

    @Test
    void debeRetornarBadRequestCuandoElListadoDeCapacidadesVieneVacio() {
        // When
        Mono<Void> resultMono = deleteCapacidadesUseCase.deleteCapacidades(List.of());

        // Then
        StepVerifier.create(resultMono)
                .expectErrorSatisfies(error -> {
                    assertThat(error).isInstanceOf(BusinessException.class);
                    BusinessException businessException = (BusinessException) error;
                    assertThat(businessException.getTechnicalMessage()).isEqualTo(TechnicalMessage.CAPACITY_DELETE_IDS_REQUIRED);
                })
                .verify();

        verifyNoInteractions(capacidadReaderPort, capacidadWriterPort, technologyDeletionGateway);
    }
}