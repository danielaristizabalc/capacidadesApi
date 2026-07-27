package com.example.resilient_api.application.config;

import com.example.resilient_api.domain.api.CapacidadServicePort;
import com.example.resilient_api.domain.spi.CapacidadPersistencePort;
import com.example.resilient_api.domain.spi.TechnologyValidatorGateway;
import com.example.resilient_api.domain.usecase.CapacidadUseCase;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CapacidadUseCaseConfig {

    @Bean
    public CapacidadServicePort capacidadServicePort(TechnologyValidatorGateway technologyValidatorGateway,
                                                     CapacidadPersistencePort capacidadPersistencePort) {
        return new CapacidadUseCase(technologyValidatorGateway, capacidadPersistencePort);
    }
}