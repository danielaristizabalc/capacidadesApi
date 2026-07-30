package com.example.resilient_api.infrastructure.entrypoints;

import com.example.resilient_api.infrastructure.entrypoints.handler.CapacidadHandlerImpl;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.ServerResponse;

import static org.springframework.web.reactive.function.server.RequestPredicates.GET;
import static org.springframework.web.reactive.function.server.RequestPredicates.POST;
import static org.springframework.web.reactive.function.server.RouterFunctions.route;

@Configuration
public class CapacidadRouterRest {

    @Bean
    public RouterFunction<ServerResponse> capacidadRouterFunction(CapacidadHandlerImpl capacidadHandler) {
        return route(POST("/ability"), capacidadHandler::createCapacidad)
                .andRoute(GET("/ability"), capacidadHandler::listCapacidades)
                .andRoute(POST("/ability/list-by-ids"), capacidadHandler::listCapacidadesByIds);
    }
}