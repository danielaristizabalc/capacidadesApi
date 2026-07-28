package com.example.resilient_api.infrastructure.adapters.technologyvalidatoradapter;

import com.example.resilient_api.domain.enums.TechnicalMessage;
import com.example.resilient_api.domain.exceptions.TechnicalException;
import com.example.resilient_api.domain.model.TechnologyInfo;
import com.example.resilient_api.domain.spi.TechnologyValidatorGateway;
import com.example.resilient_api.infrastructure.adapters.technologyvalidatoradapter.dto.TechnologyValidationRequest;
import com.example.resilient_api.infrastructure.adapters.technologyvalidatoradapter.dto.TechnologyValidationResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.List;

@Component
@Slf4j
public class TechnologyValidatorAdapter implements TechnologyValidatorGateway {

    private final WebClient webClient;

    public TechnologyValidatorAdapter(@Qualifier("technologyValidatorWebClient") WebClient webClient) {
        this.webClient = webClient;
    }

    @Override
    public Mono<List<TechnologyInfo>> validateTechnologies(List<Long> technologyIds) {
        log.info("Starting technology validation for ids: {}", technologyIds);
        return webClient.post()
                .uri("/technology/validate")
                .bodyValue(new TechnologyValidationRequest(technologyIds))
                .retrieve()
                .onStatus(HttpStatusCode::is4xxClientError, this::buildErrorResponse)
                .onStatus(HttpStatusCode::is5xxServerError, this::buildErrorResponse)
                .bodyToFlux(TechnologyValidationResponse.class)
                .map(response -> new TechnologyInfo(response.id(), response.name()))
                .collectList()
                .doOnNext(validatedIds -> log.info("Received validated technologies: {}", validatedIds))
                .doOnError(error -> log.error("Error validating technologies", error));
    }

    private Mono<Throwable> buildErrorResponse(ClientResponse response) {
        return response.bodyToMono(String.class)
                .defaultIfEmpty("Technology validation error")
                .flatMap(errorBody -> {
                    log.error("Technology validation error body: {}", errorBody);
                    return Mono.error(new TechnicalException(TechnicalMessage.INTERNAL_ERROR_IN_ADAPTERS));
                });
    }
}