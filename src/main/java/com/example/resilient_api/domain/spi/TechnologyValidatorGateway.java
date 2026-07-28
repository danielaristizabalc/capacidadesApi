package com.example.resilient_api.domain.spi;

import com.example.resilient_api.domain.model.TechnologyInfo;
import reactor.core.publisher.Mono;

import java.util.List;

public interface TechnologyValidatorGateway {
    Mono<List<TechnologyInfo>> validateTechnologies(List<Long> technologyIds);
}