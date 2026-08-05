package com.example.resilient_api.application.config;

import com.example.resilient_api.domain.api.DeleteCapacidadesPort;
import com.example.resilient_api.domain.spi.TechnologyDeletionGateway;
import com.example.resilient_api.domain.api.ListCapacidadesPort;
import com.example.resilient_api.domain.api.ListCapacidadesByIdsPort;
import com.example.resilient_api.domain.api.RegisterCapacidadPort;
import com.example.resilient_api.domain.spi.CapacidadReaderPort;
import com.example.resilient_api.domain.spi.CapacidadWriterPort;
import com.example.resilient_api.domain.spi.TechnologyValidatorGateway;
import com.example.resilient_api.domain.usecase.DeleteCapacidadesUseCase;
import com.example.resilient_api.domain.usecase.ListCapacidadesByIdsUseCase;
import com.example.resilient_api.domain.usecase.ListCapacidadesUseCase;
import com.example.resilient_api.domain.usecase.RegisterCapacidadUseCase;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuración de casos de uso para Capacidades.
 * Registra los beans para registro y listado de capacidades.
 */
@Configuration
public class CapacidadUseCaseConfig {

    @Bean
    public RegisterCapacidadPort registerCapacidadPort(
            TechnologyValidatorGateway technologyValidatorGateway,
            CapacidadWriterPort capacidadWriterPort) {
        return new RegisterCapacidadUseCase(technologyValidatorGateway, capacidadWriterPort);
    }

    @Bean
    public ListCapacidadesPort listCapacidadesPort(
            CapacidadReaderPort capacidadReaderPort,
            TechnologyValidatorGateway technologyValidatorGateway) {
        return new ListCapacidadesUseCase(capacidadReaderPort, technologyValidatorGateway);
    }

    @Bean
    public ListCapacidadesByIdsPort listCapacidadesByIdsPort(
            CapacidadReaderPort capacidadReaderPort,
            TechnologyValidatorGateway technologyValidatorGateway) {
        return new ListCapacidadesByIdsUseCase(capacidadReaderPort, technologyValidatorGateway);
    }

    @Bean
    public DeleteCapacidadesPort deleteCapacidadesPort(
            CapacidadReaderPort capacidadReaderPort,
            CapacidadWriterPort capacidadWriterPort,
            TechnologyDeletionGateway technologyDeletionGateway) {
        return new DeleteCapacidadesUseCase(capacidadReaderPort, capacidadWriterPort, technologyDeletionGateway);
    }
}
