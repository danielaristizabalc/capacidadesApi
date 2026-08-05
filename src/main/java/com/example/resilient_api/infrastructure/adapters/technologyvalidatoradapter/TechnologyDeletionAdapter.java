package com.example.resilient_api.infrastructure.adapters.technologyvalidatoradapter;

import com.example.resilient_api.domain.enums.TechnicalMessage;
import com.example.resilient_api.domain.exceptions.TechnicalException;
import com.example.resilient_api.domain.spi.TechnologyDeletionGateway;
import com.example.resilient_api.infrastructure.adapters.technologyvalidatoradapter.dto.TechnologyDeleteRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.List;

@Component
@Slf4j
public class TechnologyDeletionAdapter implements TechnologyDeletionGateway {

    private final WebClient webClient;

    public TechnologyDeletionAdapter(@Qualifier("technologyValidatorWebClient") WebClient webClient) {
        this.webClient = webClient;
    }

    @Override
    public Mono<Void> deleteTechnologies(List<Long> technologyIds) {
        log.info("Deleting technologies: {}", technologyIds);
        return webClient.method(HttpMethod.DELETE)
                .uri("/technology")
                .bodyValue(new TechnologyDeleteRequest(technologyIds))
                .retrieve()
                .onStatus(HttpStatusCode::is4xxClientError, this::buildErrorResponse)
                .onStatus(HttpStatusCode::is5xxServerError, this::buildErrorResponse)
                .bodyToMono(Void.class)
                .doOnError(error -> log.error("Error deleting technologies", error));
    }

    private Mono<Throwable> buildErrorResponse(ClientResponse response) {
        return response.bodyToMono(String.class)
                .defaultIfEmpty("Technology deletion error")
                .flatMap(errorBody -> {
                    log.error("Technology deletion error body: {}", errorBody);
                    return Mono.error(new TechnicalException(TechnicalMessage.INTERNAL_ERROR_IN_ADAPTERS));
                });
    }
}