package com.example.resilient_api.domain.usecase;

import com.example.resilient_api.domain.api.CapacidadServicePort;
import com.example.resilient_api.domain.enums.TechnicalMessage;
import com.example.resilient_api.domain.exceptions.BusinessException;
import com.example.resilient_api.domain.model.Capacidad;
import com.example.resilient_api.domain.spi.CapacidadPersistencePort;
import com.example.resilient_api.domain.spi.TechnologyValidatorGateway;
import reactor.core.publisher.Mono;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public class CapacidadUseCase implements CapacidadServicePort {

    private final TechnologyValidatorGateway technologyValidatorGateway;
    private final CapacidadPersistencePort capacidadPersistencePort;

    public CapacidadUseCase(TechnologyValidatorGateway technologyValidatorGateway,
                            CapacidadPersistencePort capacidadPersistencePort) {
        this.technologyValidatorGateway = technologyValidatorGateway;
        this.capacidadPersistencePort = capacidadPersistencePort;
    }

    @Override
    public Mono<Capacidad> registerCapacidad(Capacidad capacidad) {
        return Mono.just(capacidad)
                .flatMap(this::validateTecnologias)
                .flatMap(this::validateTecnologiasInTechnologyService)
                .flatMap(this::validateTecnologiesAreAvailable)
                .flatMap(capacidadPersistencePort::save);
    }

    private Mono<Capacidad> validateTecnologias(Capacidad capacidad) {
        if (capacidad.tecnologias() == null || capacidad.tecnologias().size() < 3 || capacidad.tecnologias().size() > 20) {
            return Mono.error(new BusinessException(TechnicalMessage.CAPACITY_INVALID_TECHNOLOGIES));
        }

        if (capacidad.tecnologias().stream().anyMatch(Objects::isNull)) {
            return Mono.error(new BusinessException(TechnicalMessage.CAPACITY_TECHNOLOGY_IDS_REQUIRED));
        }

        if (hasDuplicatedTecnologias(capacidad.tecnologias())) {
            return Mono.error(new BusinessException(TechnicalMessage.CAPACITY_DUPLICATED_TECHNOLOGIES));
        }

        return Mono.just(capacidad);
    }

    private Mono<Capacidad> validateTecnologiasInTechnologyService(Capacidad capacidad) {
        List<Long> technologyIds = capacidad.tecnologias();

        return technologyValidatorGateway.validateTechnologies(technologyIds)
                .filter(validatedIds -> validatedIds.size() == technologyIds.size()
                        && validatedIds.containsAll(technologyIds))
                .switchIfEmpty(Mono.error(new BusinessException(TechnicalMessage.CAPACITY_TECHNOLOGIES_NOT_FOUND)))
                .thenReturn(capacidad);
    }

    private Mono<Capacidad> validateTecnologiesAreAvailable(Capacidad capacidad) {
        List<Long> technologyIds = capacidad.tecnologias();

        return capacidadPersistencePort.hasAnyTechnologyAssigned(technologyIds)
                .filter(assigned -> !assigned)
                .switchIfEmpty(Mono.error(new BusinessException(TechnicalMessage.CAPACITY_TECHNOLOGY_ALREADY_ASSIGNED)))
                .thenReturn(capacidad);
    }

        private boolean hasDuplicatedTecnologias(java.util.List<Long> tecnologias) {
        Set<String> identifiers = new HashSet<>();
        return tecnologias.stream()
            .map(this::technologyKey)
                .anyMatch(identifier -> !identifiers.add(identifier));
    }

        private String technologyKey(Long technologyId) {
        return "ID-" + technologyId;
    }
}