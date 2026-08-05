package com.example.resilient_api.infrastructure.entrypoints.handler;

import com.example.resilient_api.domain.api.DeleteCapacidadesPort;
import com.example.resilient_api.domain.api.ListCapacidadesByIdsPort;
import com.example.resilient_api.domain.api.ListCapacidadesPort;
import com.example.resilient_api.domain.api.RegisterCapacidadPort;
import com.example.resilient_api.domain.enums.TechnicalMessage;
import com.example.resilient_api.domain.exceptions.BusinessException;
import com.example.resilient_api.domain.exceptions.TechnicalException;
import com.example.resilient_api.domain.model.Capacidad;
import com.example.resilient_api.domain.model.CapacidadPageResult;
import com.example.resilient_api.domain.model.CapacidadResumen;
import com.example.resilient_api.domain.model.TechnologyInfo;
import com.example.resilient_api.infrastructure.entrypoints.dto.CapacidadDTO;
import com.example.resilient_api.infrastructure.entrypoints.dto.CapacidadIdsDTO;
import com.example.resilient_api.infrastructure.entrypoints.mapper.CapacidadMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.ServerResponse;
import reactor.core.publisher.Mono;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.web.reactive.function.server.RequestPredicates.GET;
import static org.springframework.web.reactive.function.server.RequestPredicates.POST;
import static org.springframework.web.reactive.function.server.RouterFunctions.route;

@ExtendWith(MockitoExtension.class)
class CapacidadHandlerImplTest {

    private static final String ABILITY_PATH = "/ability";
    private static final String ABILITY_BY_IDS_PATH = "/ability/list-by-ids";
    private static final String CAPACIDAD_NOMBRE = "Capacidad Java";
    private static final String CAPACIDAD_DESCRIPCION = "Gestiona APIs reactivas";
    private static final String JSON_NOMBRE = "nombre";
    private static final String JSON_CODE_PATH = "$.code";
    private static final String JSON_MESSAGE_PATH = "$.message";
    private static final String JSON_IDENTIFIER_PATH = "$.identifier";
    private static final String JSON_ERRORS_CODE_PATH = "$.errors[0].code";
    private static final String JSON_ERRORS_MESSAGE_PATH = "$.errors[0].message";
    private static final String JSON_ERRORS_PARAM_PATH = "$.errors[0].param";

    @Mock
    private RegisterCapacidadPort registerCapacidadPort;

        @Mock
        private DeleteCapacidadesPort deleteCapacidadesPort;

    @Mock
    private ListCapacidadesPort listCapacidadesPort;

    @Mock
    private ListCapacidadesByIdsPort listCapacidadesByIdsPort;

    @Mock
    private CapacidadMapper capacidadMapper;

    @InjectMocks
    private CapacidadHandlerImpl capacidadHandler;

    private WebTestClient webTestClient;
    private CapacidadDTO capacidadDTO;
    private Capacidad capacidad;
    private Capacidad capacidadGuardada;
    private CapacidadDTO capacidadRespuestaDTO;

    @BeforeEach
    void setUp() {
        capacidadDTO = CapacidadDTO.builder()
                .nombre(CAPACIDAD_NOMBRE)
                .descripcion(CAPACIDAD_DESCRIPCION)
                .tecnologias(List.of(1L, 2L, 3L))
                .build();
        capacidad = new Capacidad(null, CAPACIDAD_NOMBRE, CAPACIDAD_DESCRIPCION, List.of(1L, 2L, 3L));
        capacidadGuardada = new Capacidad(10L, CAPACIDAD_NOMBRE, CAPACIDAD_DESCRIPCION, List.of(1L, 2L, 3L));
        capacidadRespuestaDTO = CapacidadDTO.builder()
                .id(10L)
                .nombre(CAPACIDAD_NOMBRE)
                .descripcion(CAPACIDAD_DESCRIPCION)
                .tecnologias(List.of(1L, 2L, 3L))
                .build();

        RouterFunction<ServerResponse> routerFunction = route(POST(ABILITY_PATH), capacidadHandler::createCapacidad)
                .andRoute(org.springframework.web.reactive.function.server.RequestPredicates.DELETE(ABILITY_PATH), capacidadHandler::deleteCapacidades)
                .andRoute(GET(ABILITY_PATH), capacidadHandler::listCapacidades)
                .andRoute(POST(ABILITY_BY_IDS_PATH), capacidadHandler::listCapacidadesByIds);
        webTestClient = WebTestClient.bindToRouterFunction(routerFunction).build();
    }

    @Test
    void debeEliminarCapacidadesCuandoLaPeticionEsValida() {
        // Given
        CapacidadIdsDTO deleteCapacidadesDTO = CapacidadIdsDTO.builder()
                .capacidadIds(List.of(1L, 2L))
                .build();
        when(deleteCapacidadesPort.deleteCapacidades(List.of(1L, 2L))).thenReturn(Mono.empty());

        // When / Then
        webTestClient.method(DELETE)
                .uri(ABILITY_PATH)
                .bodyValue(deleteCapacidadesDTO)
                .exchange()
                .expectStatus().isOk()
                .expectBody(String.class)
                .isEqualTo("Registros eliminados exitosamente");

        verify(deleteCapacidadesPort).deleteCapacidades(List.of(1L, 2L));
    }

    @Test
    void debeCrearCapacidadCuandoLaPeticionEsValida() {
        // Given
        when(capacidadMapper.capacidadDTOToCapacidad(capacidadDTO)).thenReturn(capacidad);
        when(registerCapacidadPort.registerCapacidad(capacidad)).thenReturn(Mono.just(capacidadGuardada));
        when(capacidadMapper.capacidadToCapacidadDTO(capacidadGuardada)).thenReturn(capacidadRespuestaDTO);

        // When / Then
        webTestClient.post()
                .uri(ABILITY_PATH)
                .bodyValue(capacidadDTO)
                .exchange()
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.id").isEqualTo(10)
                .jsonPath("$.nombre").isEqualTo(CAPACIDAD_NOMBRE)
                .jsonPath("$.descripcion").isEqualTo(CAPACIDAD_DESCRIPCION)
                .jsonPath("$.tecnologias.length()").isEqualTo(3);

        verify(capacidadMapper).capacidadDTOToCapacidad(capacidadDTO);
        verify(registerCapacidadPort).registerCapacidad(capacidad);
        verify(capacidadMapper).capacidadToCapacidadDTO(capacidadGuardada);
    }

    @Test
    void debeRetornarBadRequestCuandoCreateCapacidadFallaPorReglasDeNegocio() {
        // Given
        BusinessException businessException = new BusinessException(TechnicalMessage.CAPACITY_INVALID_TECHNOLOGIES);
        when(capacidadMapper.capacidadDTOToCapacidad(capacidadDTO)).thenReturn(capacidad);
        when(registerCapacidadPort.registerCapacidad(capacidad)).thenReturn(Mono.error(businessException));

        // When / Then
        webTestClient.post()
                .uri(ABILITY_PATH)
                .bodyValue(capacidadDTO)
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath(JSON_CODE_PATH).isEqualTo(TechnicalMessage.INVALID_PARAMETERS.getCode())
                .jsonPath(JSON_MESSAGE_PATH).isEqualTo(TechnicalMessage.INVALID_PARAMETERS.getMessage())
                .jsonPath(JSON_IDENTIFIER_PATH).isEqualTo(ABILITY_PATH)
                .jsonPath(JSON_ERRORS_CODE_PATH).isEqualTo(TechnicalMessage.CAPACITY_INVALID_TECHNOLOGIES.getCode())
                .jsonPath(JSON_ERRORS_MESSAGE_PATH).isEqualTo(TechnicalMessage.CAPACITY_INVALID_TECHNOLOGIES.getMessage())
                .jsonPath(JSON_ERRORS_PARAM_PATH).isEqualTo(TechnicalMessage.CAPACITY_INVALID_TECHNOLOGIES.getParam());

        verify(capacidadMapper).capacidadDTOToCapacidad(capacidadDTO);
        verify(registerCapacidadPort).registerCapacidad(capacidad);
        verify(capacidadMapper, never()).capacidadToCapacidadDTO(any());
    }

    @Test
    void debeListarCapacidadesCuandoLaPeticionEsValida() {
        // Given
        CapacidadResumen capacidadResumen = new CapacidadResumen(
                11L,
                "Capacidad Spring",
                "Listado paginado",
                2,
                List.of(new TechnologyInfo(1L, "Java"), new TechnologyInfo(2L, "SQL"))
        );
        CapacidadPageResult pageResult = new CapacidadPageResult(List.of(capacidadResumen), 2L, 5L, 11L, 3L);
        when(listCapacidadesPort.listCapacidades(2L, 5L, JSON_NOMBRE, "desc")).thenReturn(Mono.just(pageResult));

        // When / Then
        webTestClient.get()
                .uri(uriBuilder -> uriBuilder.path(ABILITY_PATH)
                        .queryParam("page", "2")
                        .queryParam("size", "5")
                        .queryParam("sortBy", JSON_NOMBRE)
                        .queryParam("sortDirection", "desc")
                        .build())
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.page").isEqualTo(2)
                .jsonPath("$.size").isEqualTo(5)
                .jsonPath("$.totalElements").isEqualTo(11)
                .jsonPath("$.totalPages").isEqualTo(3)
                .jsonPath("$.content.length()").isEqualTo(1)
                .jsonPath("$.content[0].id").isEqualTo(11)
                .jsonPath("$.content[0].nombre").isEqualTo("Capacidad Spring")
                .jsonPath("$.content[0].tecnologias.length()").isEqualTo(2)
                .jsonPath("$.content[0].tecnologias[0].id").isEqualTo(1)
                .jsonPath("$.content[0].tecnologias[0].name").isEqualTo("Java");

        verify(listCapacidadesPort).listCapacidades(2L, 5L, JSON_NOMBRE, "desc");
        verifyNoInteractions(registerCapacidadPort);
    }

    @Test
    void debeRetornarBadRequestCuandoPageEsInvalida() {
        // When / Then
        webTestClient.get()
                .uri(uriBuilder -> uriBuilder.path(ABILITY_PATH)
                        .queryParam("page", "abc")
                        .build())
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath(JSON_CODE_PATH).isEqualTo(TechnicalMessage.INVALID_PARAMETERS.getCode())
                .jsonPath(JSON_MESSAGE_PATH).isEqualTo(TechnicalMessage.INVALID_PARAMETERS.getMessage())
                .jsonPath(JSON_IDENTIFIER_PATH).isEqualTo(ABILITY_PATH)
                .jsonPath(JSON_ERRORS_CODE_PATH).isEqualTo(TechnicalMessage.INVALID_PARAMETERS.getCode())
                .jsonPath(JSON_ERRORS_MESSAGE_PATH).isEqualTo(TechnicalMessage.INVALID_PARAMETERS.getMessage())
                .jsonPath(JSON_ERRORS_PARAM_PATH).doesNotExist();

        verifyNoInteractions(listCapacidadesPort, registerCapacidadPort, capacidadMapper);
    }

    @Test
    void debeListarCapacidadesPorIdsCuandoLaPeticionEsValida() {
        // Given
        CapacidadResumen capacidadResumen = new CapacidadResumen(
                20L,
                "Capacidad Observabilidad",
                "Consulta por ids",
                1,
                List.of(new TechnologyInfo(7L, "Grafana"))
        );
        when(listCapacidadesByIdsPort.listCapacidadesByIds(List.of(1L, 2L))).thenReturn(Mono.just(List.of(capacidadResumen)));

        // When / Then
        webTestClient.post()
                .uri(ABILITY_BY_IDS_PATH)
                .bodyValue(CapacidadIdsDTO.builder().capacidadIds(List.of(1L, 2L)).build())
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$[0].id").isEqualTo(20)
                .jsonPath("$[0].nombre").isEqualTo("Capacidad Observabilidad")
                .jsonPath("$[0].tecnologias.length()").isEqualTo(1)
                .jsonPath("$[0].tecnologias[0].id").isEqualTo(7)
                .jsonPath("$[0].tecnologias[0].name").isEqualTo("Grafana");

        verify(listCapacidadesByIdsPort).listCapacidadesByIds(List.of(1L, 2L));
    }

    @Test
    void debeRetornarErrorInternoCuandoListarCapacidadesPorIdsFallaTecnologicamente() {
        // Given
        TechnicalException technicalException = new TechnicalException(TechnicalMessage.INTERNAL_ERROR_IN_ADAPTERS);
        when(listCapacidadesByIdsPort.listCapacidadesByIds(List.of(1L, 2L))).thenReturn(Mono.error(technicalException));

        // When / Then
        webTestClient.post()
                .uri(ABILITY_BY_IDS_PATH)
                .bodyValue(CapacidadIdsDTO.builder().capacidadIds(List.of(1L, 2L)).build())
                .exchange()
                .expectStatus().isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR)
                .expectBody()
                .jsonPath(JSON_CODE_PATH).isEqualTo(TechnicalMessage.INTERNAL_ERROR.getCode())
                .jsonPath(JSON_MESSAGE_PATH).isEqualTo(TechnicalMessage.INTERNAL_ERROR.getMessage())
                .jsonPath(JSON_IDENTIFIER_PATH).isEqualTo(ABILITY_BY_IDS_PATH)
                .jsonPath(JSON_ERRORS_CODE_PATH).isEqualTo(TechnicalMessage.INTERNAL_ERROR_IN_ADAPTERS.getCode())
                .jsonPath(JSON_ERRORS_MESSAGE_PATH).isEqualTo(TechnicalMessage.INTERNAL_ERROR_IN_ADAPTERS.getMessage())
                .jsonPath(JSON_ERRORS_PARAM_PATH).doesNotExist();

        verify(listCapacidadesByIdsPort).listCapacidadesByIds(List.of(1L, 2L));
    }
}