package com.example.resilient_api.domain.usecase;

import com.example.resilient_api.domain.api.DeleteCapacidadesPort;
import com.example.resilient_api.domain.enums.TechnicalMessage;
import com.example.resilient_api.domain.exceptions.BusinessException;
import com.example.resilient_api.domain.model.Capacidad;
import com.example.resilient_api.domain.spi.CapacidadReaderPort;
import com.example.resilient_api.domain.spi.CapacidadWriterPort;
import com.example.resilient_api.domain.spi.TechnologyDeletionGateway;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

public class DeleteCapacidadesUseCase implements DeleteCapacidadesPort {

    private final CapacidadReaderPort capacidadReaderPort;
    private final CapacidadWriterPort capacidadWriterPort;
    private final TechnologyDeletionGateway technologyDeletionGateway;

    public DeleteCapacidadesUseCase(CapacidadReaderPort capacidadReaderPort,
                                    CapacidadWriterPort capacidadWriterPort,
                                    TechnologyDeletionGateway technologyDeletionGateway) {
        this.capacidadReaderPort = capacidadReaderPort;
        this.capacidadWriterPort = capacidadWriterPort;
        this.technologyDeletionGateway = technologyDeletionGateway;
    }

    @Override
    public Mono<Void> deleteCapacidades(List<Long> capacidadIds) {
        return Mono.defer(() -> validateCapacidadIds(capacidadIds)
                .flatMap(this::removeCapacidades));
    }

    private Mono<List<Long>> validateCapacidadIds(List<Long> capacidadIds) {
        if (capacidadIds == null) {
            return Mono.error(new BusinessException(TechnicalMessage.CAPACITY_DELETE_IDS_REQUIRED));
        }

        List<Long> normalizedIds = normalizeIds(capacidadIds);

        if (normalizedIds.isEmpty()) {
            return Mono.error(new BusinessException(TechnicalMessage.CAPACITY_DELETE_IDS_REQUIRED));
        }

        if (normalizedIds.size() != capacidadIds.size()) {
            return Mono.error(new BusinessException(TechnicalMessage.CAPACITY_DELETE_DUPLICATED_IDS));
        }

        return Mono.just(normalizedIds);
    }

    private Mono<Void> removeCapacidades(List<Long> capacidadIds) {
        return capacidadReaderPort.findByIds(capacidadIds)
                .flatMap(capacidades -> validateFoundCapacidades(capacidadIds, capacidades)
                .flatMap(this::deleteFromResolvedCapacities));
    }

    private Mono<List<Capacidad>> validateFoundCapacidades(List<Long> requestedIds, List<Capacidad> capacidades) {
        Set<Long> foundIds = capacidades.stream()
                .map(Capacidad::id)
                .collect(Collectors.toSet());

        if (foundIds.size() != requestedIds.size() || !foundIds.containsAll(requestedIds)) {
            return Mono.error(new BusinessException(TechnicalMessage.CAPACITY_DELETE_NOT_FOUND));
        }

        return Mono.just(capacidades);
    }

    private Mono<Void> deleteFromResolvedCapacities(List<Capacidad> capacidades) {
        List<Long> capacidadIds = capacidades.stream()
            .map(Capacidad::id)
            .toList();

        return capacidadReaderPort.findSharedTechnologyIdsByCapacidadIds(capacidadIds)
            .flatMap(sharedTechnologyIds -> {
                if (!sharedTechnologyIds.isEmpty()) {
                    //return Mono.error(new BusinessException(TechnicalMessage.CAPACITY_DELETE_SHARED_TECHNOLOGIES));
                    return capacidadWriterPort.deleteByIds(capacidadIds);
                }

                return capacidadReaderPort.findOrphanTechnologyIdsByCapacidadIds(capacidadIds)
                        .flatMap(orphanTechnologyIds -> orphanTechnologyIds.isEmpty()
                                ? capacidadWriterPort.deleteByIds(capacidadIds)
                                : technologyDeletionGateway.deleteTechnologies(orphanTechnologyIds)
                                .then(capacidadWriterPort.deleteByIds(capacidadIds)));
            });
    }

    private List<Long> normalizeIds(List<Long> ids) {
        return ids.stream()
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }

}