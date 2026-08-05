package com.example.resilient_api.infrastructure.entrypoints.handler;

import com.example.resilient_api.domain.api.ListCapacidadesByIdsPort;
import com.example.resilient_api.domain.api.DeleteCapacidadesPort;
import com.example.resilient_api.domain.api.ListCapacidadesPort;
import com.example.resilient_api.domain.api.RegisterCapacidadPort;
import com.example.resilient_api.domain.enums.TechnicalMessage;
import com.example.resilient_api.domain.exceptions.BusinessException;
import com.example.resilient_api.domain.exceptions.TechnicalException;
import com.example.resilient_api.domain.model.CapacidadPageResult;
import com.example.resilient_api.domain.model.CapacidadResumen;
import com.example.resilient_api.infrastructure.adapters.technologyvalidatoradapter.dto.TechnologyValidationResponse;
import com.example.resilient_api.infrastructure.entrypoints.dto.CapacidadDTO;
import com.example.resilient_api.infrastructure.entrypoints.dto.CapacidadIdsDTO;
import com.example.resilient_api.infrastructure.entrypoints.dto.CapacidadListadoDTO;
import com.example.resilient_api.infrastructure.entrypoints.dto.CapacidadPageDTO;
import com.example.resilient_api.infrastructure.entrypoints.mapper.CapacidadMapper;
import com.example.resilient_api.infrastructure.entrypoints.util.APIResponse;
import com.example.resilient_api.infrastructure.entrypoints.util.ErrorDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class CapacidadHandlerImpl {

    private final RegisterCapacidadPort registerCapacidadPort;
        private final DeleteCapacidadesPort deleteCapacidadesPort;
    private final ListCapacidadesPort listCapacidadesPort;
        private final ListCapacidadesByIdsPort listCapacidadesByIdsPort;
    private final CapacidadMapper capacidadMapper;

    public Mono<ServerResponse> createCapacidad(ServerRequest request) {
        String identifier = request.path();
        return request.bodyToMono(CapacidadDTO.class)
                .flatMap(capacidad -> registerCapacidadPort.registerCapacidad(capacidadMapper.capacidadDTOToCapacidad(capacidad)))
                .flatMap(savedCapacidad -> ServerResponse
                        .status(HttpStatus.CREATED)
                        .bodyValue(capacidadMapper.capacidadToCapacidadDTO(savedCapacidad)))
                .doOnError(ex -> log.error("Error on Capacidad", ex))
                .onErrorResume(BusinessException.class, ex -> buildErrorResponse(
                        HttpStatus.BAD_REQUEST,
                        identifier,
                        TechnicalMessage.INVALID_PARAMETERS,
                        List.of(ErrorDTO.builder()
                                .code(ex.getTechnicalMessage().getCode())
                                .message(ex.getTechnicalMessage().getMessage())
                                .param(ex.getTechnicalMessage().getParam())
                                .build())))
                .onErrorResume(TechnicalException.class, ex -> buildErrorResponse(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        identifier,
                        TechnicalMessage.INTERNAL_ERROR,
                        List.of(ErrorDTO.builder()
                                .code(ex.getTechnicalMessage().getCode())
                                .message(ex.getTechnicalMessage().getMessage())
                                .param(ex.getTechnicalMessage().getParam())
                                .build())))
                .onErrorResume(ex -> buildErrorResponse(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        identifier,
                        TechnicalMessage.INTERNAL_ERROR,
                        List.of(ErrorDTO.builder()
                                .code(TechnicalMessage.INTERNAL_ERROR.getCode())
                                .message(TechnicalMessage.INTERNAL_ERROR.getMessage())
                                .build())));
    }

    public Mono<ServerResponse> deleteCapacidades(ServerRequest request) {
        String identifier = request.path();
        return request.bodyToMono(CapacidadIdsDTO.class)
                .flatMap(body -> deleteCapacidadesPort.deleteCapacidades(body.getCapacidadIds()))
                .then(ServerResponse.ok().bodyValue("Registros eliminados exitosamente"))
                .doOnError(ex -> log.error("Error deleting capacities", ex))
                .onErrorResume(BusinessException.class, ex -> buildErrorResponse(
                        HttpStatus.BAD_REQUEST,
                        identifier,
                        TechnicalMessage.INVALID_PARAMETERS,
                        List.of(ErrorDTO.builder()
                                .code(ex.getTechnicalMessage().getCode())
                                .message(ex.getTechnicalMessage().getMessage())
                                .param(ex.getTechnicalMessage().getParam())
                                .build())))
                .onErrorResume(TechnicalException.class, ex -> buildErrorResponse(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        identifier,
                        TechnicalMessage.INTERNAL_ERROR,
                        List.of(ErrorDTO.builder()
                                .code(ex.getTechnicalMessage().getCode())
                                .message(ex.getTechnicalMessage().getMessage())
                                .param(ex.getTechnicalMessage().getParam())
                                .build())))
                .onErrorResume(ex -> buildErrorResponse(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        identifier,
                        TechnicalMessage.INTERNAL_ERROR,
                        List.of(ErrorDTO.builder()
                                .code(TechnicalMessage.INTERNAL_ERROR.getCode())
                                .message(TechnicalMessage.INTERNAL_ERROR.getMessage())
                                .build())));
    }

    public Mono<ServerResponse> listCapacidades(ServerRequest request) {
        String identifier = request.path();
        return Mono.defer(() -> {
                    long page = parseLongQueryParam(request, "page", 0L);
                    long size = parseLongQueryParam(request, "size", 10L);
                    String sortBy = request.queryParam("sortBy").orElse("nombre");
                    String sortDirection = request.queryParam("sortDirection").orElse("asc");

                    return listCapacidadesPort.listCapacidades(page, size, sortBy, sortDirection)
                            .map(this::toPageDto)
                            .flatMap(pageDto -> ServerResponse.ok().bodyValue(pageDto));
                })
                .doOnError(ex -> log.error("Error listing capacities", ex))
                .onErrorResume(BusinessException.class, ex -> buildErrorResponse(
                        HttpStatus.BAD_REQUEST,
                        identifier,
                        TechnicalMessage.INVALID_PARAMETERS,
                        List.of(ErrorDTO.builder()
                                .code(ex.getTechnicalMessage().getCode())
                                .message(ex.getTechnicalMessage().getMessage())
                                .param(ex.getTechnicalMessage().getParam())
                                .build())))
                .onErrorResume(TechnicalException.class, ex -> buildErrorResponse(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        identifier,
                        TechnicalMessage.INTERNAL_ERROR,
                        List.of(ErrorDTO.builder()
                                .code(ex.getTechnicalMessage().getCode())
                                .message(ex.getTechnicalMessage().getMessage())
                                .param(ex.getTechnicalMessage().getParam())
                                .build())))
                .onErrorResume(ex -> buildErrorResponse(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        identifier,
                        TechnicalMessage.INTERNAL_ERROR,
                        List.of(ErrorDTO.builder()
                                .code(TechnicalMessage.INTERNAL_ERROR.getCode())
                                .message(TechnicalMessage.INTERNAL_ERROR.getMessage())
                                .build())));
    }

    public Mono<ServerResponse> listCapacidadesByIds(ServerRequest request) {
        String identifier = request.path();

        return request.bodyToMono(CapacidadIdsDTO.class)
                .flatMap(body -> listCapacidadesByIdsPort.listCapacidadesByIds(body.getCapacidadIds()))
                .map(this::toListadoDtoList)
                .flatMap(capacidades -> ServerResponse.ok().bodyValue(capacidades))
                .doOnError(ex -> log.error("Error listing capacities by ids", ex))
                .onErrorResume(BusinessException.class, ex -> buildErrorResponse(
                        HttpStatus.BAD_REQUEST,
                        identifier,
                        TechnicalMessage.INVALID_PARAMETERS,
                        List.of(ErrorDTO.builder()
                                .code(ex.getTechnicalMessage().getCode())
                                .message(ex.getTechnicalMessage().getMessage())
                                .param(ex.getTechnicalMessage().getParam())
                                .build())))
                .onErrorResume(TechnicalException.class, ex -> buildErrorResponse(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        identifier,
                        TechnicalMessage.INTERNAL_ERROR,
                        List.of(ErrorDTO.builder()
                                .code(ex.getTechnicalMessage().getCode())
                                .message(ex.getTechnicalMessage().getMessage())
                                .param(ex.getTechnicalMessage().getParam())
                                .build())))
                .onErrorResume(ex -> buildErrorResponse(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        identifier,
                        TechnicalMessage.INTERNAL_ERROR,
                        List.of(ErrorDTO.builder()
                                .code(TechnicalMessage.INTERNAL_ERROR.getCode())
                                .message(TechnicalMessage.INTERNAL_ERROR.getMessage())
                                .build())));
    }

    private CapacidadPageDTO toPageDto(CapacidadPageResult pageResult) {
        return CapacidadPageDTO.builder()
                .content(pageResult.content().stream()
                        .map(this::toListadoDto)
                        .toList())
                .page(pageResult.page())
                .size(pageResult.size())
                .totalElements(pageResult.totalElements())
                .totalPages(pageResult.totalPages())
                .build();
    }

    private CapacidadListadoDTO toListadoDto(CapacidadResumen capacidadResumen) {
        return CapacidadListadoDTO.builder()
                .id(capacidadResumen.id())
                .nombre(capacidadResumen.nombre())
                .descripcion(capacidadResumen.descripcion())
                .cantidadTecnologias(capacidadResumen.cantidadTecnologias())
                .tecnologias(capacidadResumen.tecnologias().stream()
                        .map(technologyInfo -> new TechnologyValidationResponse(technologyInfo.id(), technologyInfo.name()))
                        .toList())
                .build();
    }

    private List<CapacidadListadoDTO> toListadoDtoList(List<CapacidadResumen> capacidades) {
        return capacidades.stream()
                .map(this::toListadoDto)
                .toList();
    }

    private long parseLongQueryParam(ServerRequest request, String paramName, long defaultValue) {
        return request.queryParam(paramName)
                .map(value -> {
                    try {
                        return Long.parseLong(value);
                    } catch (NumberFormatException ex) {
                        throw new BusinessException(TechnicalMessage.INVALID_PARAMETERS);
                    }
                })
                .orElse(defaultValue);
    }

    private Mono<ServerResponse> buildErrorResponse(HttpStatus httpStatus, String identifier, TechnicalMessage error,
                                                    List<ErrorDTO> errors) {
        return Mono.defer(() -> {
            APIResponse apiErrorResponse = APIResponse
                    .builder()
                    .code(error.getCode())
                    .message(error.getMessage())
                    .identifier(identifier)
                    .date(Instant.now().toString())
                    .errors(errors)
                    .build();
            return ServerResponse.status(httpStatus)
                    .bodyValue(apiErrorResponse);
        });
    }
}
