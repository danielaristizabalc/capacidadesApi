package com.example.resilient_api.infrastructure.entrypoints;

import com.example.resilient_api.infrastructure.entrypoints.handler.CapacidadHandlerImpl;
import com.example.resilient_api.infrastructure.entrypoints.dto.CapacidadDTO;
import com.example.resilient_api.infrastructure.entrypoints.dto.CapacidadIdsDTO;
import com.example.resilient_api.infrastructure.entrypoints.dto.CapacidadPageDTO;
import com.example.resilient_api.infrastructure.entrypoints.dto.CapacidadListadoDTO;
import com.example.resilient_api.infrastructure.entrypoints.util.APIResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.parameters.RequestBody;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springdoc.core.annotations.RouterOperation;
import org.springdoc.core.annotations.RouterOperations;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.ServerResponse;

import static org.springframework.web.reactive.function.server.RequestPredicates.DELETE;
import static org.springframework.web.reactive.function.server.RequestPredicates.GET;
import static org.springframework.web.reactive.function.server.RequestPredicates.POST;
import static org.springframework.web.reactive.function.server.RouterFunctions.route;

@Configuration
public class CapacidadRouterRest {

    private static final String ABILITY_PATH = "/ability";
    private static final String ABILITY_BY_IDS_PATH = "/ability/list-by-ids";

    @Bean
    @RouterOperations({
        @RouterOperation(
            path = ABILITY_PATH,
            method = RequestMethod.DELETE,
            beanClass = CapacidadHandlerImpl.class,
            beanMethod = "deleteCapacidades",
            operation = @Operation(
                operationId = "eliminarCapacidades",
                summary = "Eliminar capacidades y sus tecnologías huérfanas",
                description = "Elimina capacidades que ya no están asociadas a otros bootcamps y envía las tecnologías huérfanas al servicio de tecnologías.",
                tags = {"Capacidades"},
                requestBody = @RequestBody(
                    required = true,
                    content = @Content(schema = @Schema(implementation = CapacidadIdsDTO.class))
                ),
                responses = {
                    @ApiResponse(responseCode = "200", description = "Capacidades eliminadas con éxito",
                        content = @Content(schema = @Schema(implementation = String.class))),
                    @ApiResponse(responseCode = "400", description = "Parámetros inválidos",
                        content = @Content(schema = @Schema(implementation = APIResponse.class))),
                    @ApiResponse(responseCode = "500", description = "Error interno",
                        content = @Content(schema = @Schema(implementation = APIResponse.class)))
                }
            )
        ),
        @RouterOperation(
            path = ABILITY_PATH,
            method = RequestMethod.POST,
            beanClass = CapacidadHandlerImpl.class,
            beanMethod = "createCapacidad",
            operation = @Operation(
                operationId = "crearCapacidad",
                summary = "Crear una capacidad",
                description = "Registra una nueva capacidad con sus tecnologías asociadas.",
                tags = {"Capacidades"},
                requestBody = @RequestBody(
                    required = true,
                    content = @Content(schema = @Schema(implementation = CapacidadDTO.class))
                ),
                responses = {
                    @ApiResponse(responseCode = "201", description = "Capacidad creada con éxito",
                        content = @Content(schema = @Schema(implementation = CapacidadDTO.class))),
                    @ApiResponse(responseCode = "400", description = "Parámetros inválidos",
                        content = @Content(schema = @Schema(implementation = APIResponse.class))),
                    @ApiResponse(responseCode = "500", description = "Error interno",
                        content = @Content(schema = @Schema(implementation = APIResponse.class)))
                }
            )
        ),
        @RouterOperation(
            path = ABILITY_PATH,
            method = RequestMethod.GET,
            beanClass = CapacidadHandlerImpl.class,
            beanMethod = "listCapacidades",
            operation = @Operation(
                operationId = "listarCapacidades",
                summary = "Listar capacidades",
                description = "Obtiene capacidades paginadas con filtros de ordenamiento opcionales.",
                tags = {"Capacidades"},
                parameters = {
                    @Parameter(name = "page", in = ParameterIn.QUERY, description = "Número de página", schema = @Schema(defaultValue = "0", type = "integer", format = "int64")),
                    @Parameter(name = "size", in = ParameterIn.QUERY, description = "Tamaño de página", schema = @Schema(defaultValue = "10", type = "integer", format = "int64")),
                    @Parameter(name = "sortBy", in = ParameterIn.QUERY, description = "Campo por el que se ordena", schema = @Schema(defaultValue = "nombre")),
                    @Parameter(name = "sortDirection", in = ParameterIn.QUERY, description = "Dirección del orden", schema = @Schema(defaultValue = "asc"))
                },
                responses = {
                    @ApiResponse(responseCode = "200", description = "Capacidades obtenidas con éxito",
                        content = @Content(schema = @Schema(implementation = CapacidadPageDTO.class))),
                    @ApiResponse(responseCode = "400", description = "Parámetros inválidos",
                        content = @Content(schema = @Schema(implementation = APIResponse.class))),
                    @ApiResponse(responseCode = "500", description = "Error interno",
                        content = @Content(schema = @Schema(implementation = APIResponse.class)))
                }
            )
        ),
        @RouterOperation(
            path = ABILITY_BY_IDS_PATH,
            method = RequestMethod.POST,
            beanClass = CapacidadHandlerImpl.class,
            beanMethod = "listCapacidadesByIds",
            operation = @Operation(
                operationId = "listarCapacidadesPorIds",
                summary = "Listar capacidades por ids",
                description = "Obtiene una lista de capacidades filtrada por los identificadores enviados.",
                tags = {"Capacidades"},
                requestBody = @RequestBody(
                    required = true,
                    content = @Content(schema = @Schema(implementation = CapacidadIdsDTO.class))
                ),
                responses = {
                    @ApiResponse(responseCode = "200", description = "Capacidades obtenidas con éxito",
                        content = @Content(array = @io.swagger.v3.oas.annotations.media.ArraySchema(schema = @Schema(implementation = CapacidadListadoDTO.class)))),
                    @ApiResponse(responseCode = "400", description = "Parámetros inválidos",
                        content = @Content(schema = @Schema(implementation = APIResponse.class))),
                    @ApiResponse(responseCode = "500", description = "Error interno",
                        content = @Content(schema = @Schema(implementation = APIResponse.class)))
                }
            )
        )
    })
    public RouterFunction<ServerResponse> capacidadRouterFunction(CapacidadHandlerImpl capacidadHandler) {
        return route(POST(ABILITY_PATH), capacidadHandler::createCapacidad)
            .andRoute(DELETE(ABILITY_PATH), capacidadHandler::deleteCapacidades)
            .andRoute(GET(ABILITY_PATH), capacidadHandler::listCapacidades)
            .andRoute(POST(ABILITY_BY_IDS_PATH), capacidadHandler::listCapacidadesByIds);
    }
}