package com.example.resilient_api.domain.usecase;

import com.example.resilient_api.domain.api.ListCapacidadesPort;
import com.example.resilient_api.domain.model.CapacidadPageResult;
import com.example.resilient_api.domain.model.CapacidadResumen;
import com.example.resilient_api.domain.model.TechnologyInfo;
import com.example.resilient_api.domain.spi.CapacidadReaderPort;
import com.example.resilient_api.domain.spi.TechnologyValidatorGateway;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;


public class ListCapacidadesUseCase implements ListCapacidadesPort {

    private final CapacidadReaderPort capacidadReaderPort;
    private final TechnologyValidatorGateway technologyValidatorGateway;

    public ListCapacidadesUseCase(CapacidadReaderPort capacidadReaderPort,
                                  TechnologyValidatorGateway technologyValidatorGateway) {
        this.capacidadReaderPort = capacidadReaderPort;
        this.technologyValidatorGateway = technologyValidatorGateway;
    }

    @Override
    public Mono<CapacidadPageResult> listCapacidades(long page, long size, String sortBy, String sortDirection) {
        return capacidadReaderPort.findPage((int) page, (int) size, sortBy, sortDirection)
            .flatMap(this::enrichWithTechnologyNames);
    }

    private Mono<CapacidadPageResult> enrichWithTechnologyNames(CapacidadPageResult capacityPage) {
        List<Long> technologyIds = extractTechnologyIds(capacityPage);

        if (technologyIds.isEmpty()) {
            return Mono.just(buildEmptyTechnologyPageResult(capacityPage));
        }

        return technologyValidatorGateway.validateTechnologies(technologyIds)
            .map(this::buildTechnologyByIdMap)
            .map(technologyById -> buildEnrichedPageResult(capacityPage, technologyById));
    }

    private List<Long> extractTechnologyIds(CapacidadPageResult capacityPage) {
        return capacityPage.content().stream()
                .flatMap(capacidad -> capacidad.tecnologias().stream())
                .map(TechnologyInfo::id)
                .distinct()
                .toList();
    }

    private java.util.Map<Long, TechnologyInfo> buildTechnologyByIdMap(List<TechnologyInfo> technologies) {
        return technologies.stream()
                .collect(Collectors.toMap(TechnologyInfo::id, technology -> technology));
    }

    private CapacidadPageResult buildEmptyTechnologyPageResult(CapacidadPageResult capacityPage) {
        return new CapacidadPageResult(
            capacityPage.content().stream()
                .map(capacidad -> new CapacidadResumen(
                        capacidad.id(), 
                        capacidad.nombre(), 
                        capacidad.descripcion(), 
                        0, 
                        List.of()))
                .toList(),
            capacityPage.page(),
            capacityPage.size(),
            capacityPage.totalElements(),
            capacityPage.totalPages());
    }

    private CapacidadPageResult buildEnrichedPageResult(CapacidadPageResult capacityPage, 
                                                         java.util.Map<Long, TechnologyInfo> technologyById) {
        return new CapacidadPageResult(
            capacityPage.content().stream()
                .map(capacidad -> new CapacidadResumen(
                        capacidad.id(),
                        capacidad.nombre(),
                        capacidad.descripcion(),
                        capacidad.tecnologias().size(),
                        capacidad.tecnologias().stream()
                            .map(TechnologyInfo::id)
                            .map(technologyById::get)
                            .filter(Objects::nonNull)
                            .toList()))
                .toList(),
            capacityPage.page(),
            capacityPage.size(),
            capacityPage.totalElements(),
            capacityPage.totalPages());
    }
}
