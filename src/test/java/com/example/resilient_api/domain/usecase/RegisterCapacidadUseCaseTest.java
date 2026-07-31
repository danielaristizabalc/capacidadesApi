package com.example.resilient_api.domain.usecase;

import com.example.resilient_api.domain.enums.TechnicalMessage;
import com.example.resilient_api.domain.exceptions.BusinessException;
import com.example.resilient_api.domain.model.Capacidad;
import com.example.resilient_api.domain.model.TechnologyInfo;
import com.example.resilient_api.domain.spi.CapacidadWriterPort;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RegisterCapacidadUseCaseTest {

    private static final List<Long> TECHNOLOGY_IDS = List.of(1L, 2L, 3L);
    private static final String CAPACIDAD_NOMBRE = "Capacidad Java";
    private static final String CAPACIDAD_DESCRIPCION = "Gestiona APIs reactivas";
    private static final Capacidad CAPACIDAD_VALIDA = new Capacidad(null, CAPACIDAD_NOMBRE, CAPACIDAD_DESCRIPCION, TECHNOLOGY_IDS);

    @Mock
    private TechnologyValidatorGateway technologyValidatorGateway;

    @Mock
    private CapacidadWriterPort capacidadWriterPort;

    @InjectMocks
    private RegisterCapacidadUseCase registerCapacidadUseCase;

    private List<TechnologyInfo> technologiesValidated;

    @BeforeEach
    void setUp() {
        technologiesValidated = List.of(
                new TechnologyInfo(1L, "Java"),
                new TechnologyInfo(2L, "SQL"),
                new TechnologyInfo(3L, "Spring")
        );
    }

    @Test
    void debeRegistrarCapacidadCuandoLasTecnologiasSonValidasYDisponibles() {
        // Given
        Capacidad capacidadGuardada = new Capacidad(10L, CAPACIDAD_VALIDA.nombre(), CAPACIDAD_VALIDA.descripcion(), TECHNOLOGY_IDS);
        when(technologyValidatorGateway.validateTechnologies(TECHNOLOGY_IDS)).thenReturn(Mono.just(technologiesValidated));
        when(capacidadWriterPort.hasAnyTechnologyAssigned(TECHNOLOGY_IDS)).thenReturn(Mono.just(false));
        when(capacidadWriterPort.save(CAPACIDAD_VALIDA)).thenReturn(Mono.just(capacidadGuardada));

        // When
        Mono<Capacidad> resultMono = registerCapacidadUseCase.registerCapacidad(CAPACIDAD_VALIDA);

        // Then
        StepVerifier.create(resultMono)
                .assertNext(capacidad -> {
                    assertThat(capacidad.id()).isEqualTo(10L);
                    assertThat(capacidad.nombre()).isEqualTo(CAPACIDAD_VALIDA.nombre());
                    assertThat(capacidad.descripcion()).isEqualTo(CAPACIDAD_VALIDA.descripcion());
                    assertThat(capacidad.tecnologias()).isEqualTo(TECHNOLOGY_IDS);
                })
                .verifyComplete();

        verify(technologyValidatorGateway).validateTechnologies(TECHNOLOGY_IDS);
        verify(capacidadWriterPort).hasAnyTechnologyAssigned(TECHNOLOGY_IDS);
        verify(capacidadWriterPort).save(CAPACIDAD_VALIDA);
    }

    @Test
    void debeRetornarBadRequestCuandoLaCapacidadTieneMenosDeTresTecnologias() {
        // Given
        Capacidad capacidadInvalida = new Capacidad(null, CAPACIDAD_NOMBRE, CAPACIDAD_DESCRIPCION, List.of(1L, 2L));

        // When
        Mono<Capacidad> resultMono = registerCapacidadUseCase.registerCapacidad(capacidadInvalida);

        // Then
        StepVerifier.create(resultMono)
                .expectErrorSatisfies(error -> {
                    assertThat(error).isInstanceOf(BusinessException.class);
                    BusinessException businessException = (BusinessException) error;
                    assertThat(businessException.getTechnicalMessage()).isEqualTo(TechnicalMessage.CAPACITY_INVALID_TECHNOLOGIES);
                })
                .verify();

        verifyNoInteractions(technologyValidatorGateway, capacidadWriterPort);
    }

    @Test
    void debeRetornarBadRequestCuandoLaCapacidadTieneMasDeVeinteTecnologias() {
        // Given
        Capacidad capacidadInvalida = new Capacidad(null, CAPACIDAD_NOMBRE, CAPACIDAD_DESCRIPCION, List.of(
                1L, 2L, 3L, 4L, 5L, 6L, 7L, 8L, 9L, 10L,
                11L, 12L, 13L, 14L, 15L, 16L, 17L, 18L, 19L, 20L, 21L
        ));

        // When
        Mono<Capacidad> resultMono = registerCapacidadUseCase.registerCapacidad(capacidadInvalida);

        // Then
        StepVerifier.create(resultMono)
                .expectErrorSatisfies(error -> {
                    assertThat(error).isInstanceOf(BusinessException.class);
                    BusinessException businessException = (BusinessException) error;
                    assertThat(businessException.getTechnicalMessage()).isEqualTo(TechnicalMessage.CAPACITY_INVALID_TECHNOLOGIES);
                })
                .verify();

        verifyNoInteractions(technologyValidatorGateway, capacidadWriterPort);
    }

    @Test
    void debeRetornarBadRequestCuandoExisteUnaTecnologiaNula() {
        // Given
        Capacidad capacidadInvalida = new Capacidad(null, CAPACIDAD_NOMBRE, CAPACIDAD_DESCRIPCION, List.of(1L, 3L).stream().collect(java.util.stream.Collectors.toCollection(java.util.ArrayList::new)));
        capacidadInvalida.tecnologias().add(1, null);

        // When
        Mono<Capacidad> resultMono = registerCapacidadUseCase.registerCapacidad(capacidadInvalida);

        // Then
        StepVerifier.create(resultMono)
                .expectErrorSatisfies(error -> {
                    assertThat(error).isInstanceOf(BusinessException.class);
                    BusinessException businessException = (BusinessException) error;
                    assertThat(businessException.getTechnicalMessage()).isEqualTo(TechnicalMessage.CAPACITY_TECHNOLOGY_IDS_REQUIRED);
                })
                .verify();

        verifyNoInteractions(technologyValidatorGateway, capacidadWriterPort);
    }

    @Test
    void debeRetornarBadRequestCuandoExistenTecnologiasDuplicadas() {
        // Given
        Capacidad capacidadInvalida = new Capacidad(null, CAPACIDAD_NOMBRE, CAPACIDAD_DESCRIPCION, List.of(1L, 2L, 2L));

        // When
        Mono<Capacidad> resultMono = registerCapacidadUseCase.registerCapacidad(capacidadInvalida);

        // Then
        StepVerifier.create(resultMono)
                .expectErrorSatisfies(error -> {
                    assertThat(error).isInstanceOf(BusinessException.class);
                    BusinessException businessException = (BusinessException) error;
                    assertThat(businessException.getTechnicalMessage()).isEqualTo(TechnicalMessage.CAPACITY_DUPLICATED_TECHNOLOGIES);
                })
                .verify();

        verifyNoInteractions(technologyValidatorGateway, capacidadWriterPort);
    }

    @Test
    void debeRetornarBadRequestCuandoElServicioRemotoNoEncuentraTodasLasTecnologias() {
        // Given
        when(technologyValidatorGateway.validateTechnologies(TECHNOLOGY_IDS))
                .thenReturn(Mono.just(List.of(new TechnologyInfo(1L, "Java"), new TechnologyInfo(2L, "SQL"))));

        // When
        Mono<Capacidad> resultMono = registerCapacidadUseCase.registerCapacidad(CAPACIDAD_VALIDA);

        // Then
        StepVerifier.create(resultMono)
                .expectErrorSatisfies(error -> {
                    assertThat(error).isInstanceOf(BusinessException.class);
                    BusinessException businessException = (BusinessException) error;
                    assertThat(businessException.getTechnicalMessage()).isEqualTo(TechnicalMessage.CAPACITY_TECHNOLOGIES_NOT_FOUND);
                })
                .verify();

        verify(technologyValidatorGateway).validateTechnologies(TECHNOLOGY_IDS);
        verify(capacidadWriterPort, never()).hasAnyTechnologyAssigned(any());
        verify(capacidadWriterPort, never()).save(any());
    }

    @Test
    void debeRetornarBadRequestCuandoAlgunaTecnologiaYaEstaAsignada() {
        // Given
        when(technologyValidatorGateway.validateTechnologies(TECHNOLOGY_IDS)).thenReturn(Mono.just(technologiesValidated));
        when(capacidadWriterPort.hasAnyTechnologyAssigned(TECHNOLOGY_IDS)).thenReturn(Mono.just(true));

        // When
        Mono<Capacidad> resultMono = registerCapacidadUseCase.registerCapacidad(CAPACIDAD_VALIDA);

        // Then
        StepVerifier.create(resultMono)
                .expectErrorSatisfies(error -> {
                    assertThat(error).isInstanceOf(BusinessException.class);
                    BusinessException businessException = (BusinessException) error;
                    assertThat(businessException.getTechnicalMessage()).isEqualTo(TechnicalMessage.CAPACITY_TECHNOLOGY_ALREADY_ASSIGNED);
                })
                .verify();

        verify(technologyValidatorGateway).validateTechnologies(TECHNOLOGY_IDS);
        verify(capacidadWriterPort).hasAnyTechnologyAssigned(TECHNOLOGY_IDS);
        verify(capacidadWriterPort, never()).save(any());
    }
}