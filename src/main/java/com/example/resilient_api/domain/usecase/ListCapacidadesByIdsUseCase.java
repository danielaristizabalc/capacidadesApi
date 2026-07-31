package com.example.resilient_api.domain.usecase;

import com.example.resilient_api.domain.api.ListCapacidadesByIdsPort;
import com.example.resilient_api.domain.enums.TechnicalMessage;
import com.example.resilient_api.domain.exceptions.BusinessException;
import com.example.resilient_api.domain.model.Capacidad;
import com.example.resilient_api.domain.model.CapacidadResumen;
import com.example.resilient_api.domain.model.TechnologyInfo;
import com.example.resilient_api.domain.spi.CapacidadReaderPort;
import com.example.resilient_api.domain.spi.TechnologyValidatorGateway;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

public class ListCapacidadesByIdsUseCase implements ListCapacidadesByIdsPort {

    private final CapacidadReaderPort capacidadReaderPort;
    private final TechnologyValidatorGateway technologyValidatorGateway;

    public ListCapacidadesByIdsUseCase(CapacidadReaderPort capacidadReaderPort,
                                       TechnologyValidatorGateway technologyValidatorGateway) {
        this.capacidadReaderPort = capacidadReaderPort;
        this.technologyValidatorGateway = technologyValidatorGateway;
    }

    @Override
    public Mono<List<CapacidadResumen>> listCapacidadesByIds(List<Long> capacidadIds) {
        if (capacidadIds == null || capacidadIds.isEmpty() || capacidadIds.stream().anyMatch(Objects::isNull)) {
            return Mono.error(new BusinessException(TechnicalMessage.CAPACITY_IDS_REQUIRED));
        }

        List<Long> normalizedIds = capacidadIds.stream().distinct().toList();
        return capacidadReaderPort.findByIds(normalizedIds)
                .flatMap(this::enrichWithTechnologyNames);
    }

    private Mono<List<CapacidadResumen>> enrichWithTechnologyNames(List<Capacidad> capacidades) {
        List<Long> technologyIds = capacidades.stream()
                                .flatMap(capacidad -> capacidad.tecnologias().stream())
                .distinct()
                .toList();

        if (technologyIds.isEmpty()) {
            return Mono.just(capacidades.stream()
                    .map(capacidad -> new CapacidadResumen(
                            capacidad.id(),
                            capacidad.nombre(),
                            capacidad.descripcion(),
                            0,
                            List.of()))
                    .toList());
        }

        return technologyValidatorGateway.validateTechnologies(technologyIds)
                .flatMap(validatedTechnologies -> {
                    Map<Long, TechnologyInfo> technologyById = buildTechnologyByIdMap(validatedTechnologies);

                    if (technologyById.size() != technologyIds.size() || !technologyById.keySet().containsAll(technologyIds)) {
                        return Mono.error(new BusinessException(TechnicalMessage.CAPACITY_TECHNOLOGIES_NOT_FOUND));
                    }

                    List<CapacidadResumen> response = capacidades.stream()
                            .map(capacidad -> new CapacidadResumen(
                                    capacidad.id(),
                                    capacidad.nombre(),
                                    capacidad.descripcion(),
                                    capacidad.tecnologias().size(),
                                    capacidad.tecnologias().stream()
                                            .map(technologyById::get)
                                            .filter(Objects::nonNull)
                                            .toList()))
                            .toList();

                    return Mono.just(response);
                });
    }

    private Map<Long, TechnologyInfo> buildTechnologyByIdMap(List<TechnologyInfo> technologies) {
        return technologies.stream()
                .collect(Collectors.toMap(TechnologyInfo::id, technology -> technology));
    }
}