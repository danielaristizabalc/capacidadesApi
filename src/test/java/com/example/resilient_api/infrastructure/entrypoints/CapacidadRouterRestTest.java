package com.example.resilient_api.infrastructure.entrypoints;

import com.example.resilient_api.infrastructure.entrypoints.handler.CapacidadHandlerImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.ServerResponse;
import org.springframework.test.web.reactive.server.WebTestClient;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CapacidadRouterRestTest {

    private static final String ABILITY_PATH = "/ability";
    private static final String ABILITY_BY_IDS_PATH = "/ability/list-by-ids";

    @Mock
    private CapacidadHandlerImpl capacidadHandler;

    private WebTestClient webTestClient;

    @BeforeEach
    void setUp() {
        RouterFunction<ServerResponse> routerFunction = new CapacidadRouterRest().capacidadRouterFunction(capacidadHandler);
        webTestClient = WebTestClient.bindToRouterFunction(routerFunction).build();
    }

    @Test
    void debeResolverCreateCapacidadCuandoRecibePostAbility() {
        // Given
        when(capacidadHandler.createCapacidad(any())).thenReturn(ServerResponse.status(HttpStatus.CREATED).build());

        // When
        webTestClient.post()
                .uri(ABILITY_PATH)
                .exchange()
                .expectStatus().isEqualTo(HttpStatus.CREATED);

        // Then
        verify(capacidadHandler).createCapacidad(any());
    }

    @Test
    void debeResolverListCapacidadesCuandoRecibeGetAbility() {
        // Given
        when(capacidadHandler.listCapacidades(any()))
                .thenReturn(ServerResponse.ok().build());

        // When
        webTestClient.get()
                .uri(ABILITY_PATH)
                .exchange()
                .expectStatus().isOk();

        // Then
        verify(capacidadHandler).listCapacidades(any());
    }

    @Test
    void debeResolverListCapacidadesByIdsCuandoRecibePostAbilityListByIds() {
        // Given
        when(capacidadHandler.listCapacidadesByIds(any())).thenReturn(ServerResponse.ok().build());

        // When
        webTestClient.post()
                .uri(ABILITY_BY_IDS_PATH)
                .exchange()
                .expectStatus().isOk();

        // Then
        verify(capacidadHandler).listCapacidadesByIds(any());
    }

    @Test
        void debeNoResolverRutaCuandoLaPeticionNoCoincideConNingunEndpoint() {
        // Given
        // When
        webTestClient.delete()
                .uri(ABILITY_PATH)
                .exchange()
                .expectStatus().isNotFound();

        // Then
        verifyNoInteractions(capacidadHandler);
    }
}