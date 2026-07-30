package com.example.resilient_api.domain.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Getter
public enum TechnicalMessage {

    INTERNAL_ERROR("500","Something went wrong, please try again", ""),
    INTERNAL_ERROR_IN_ADAPTERS("PRC501","Something went wrong in adapters, please try again", ""),
    INVALID_REQUEST("400", "Bad Request, please verify data", ""),
    INVALID_PARAMETERS(INVALID_REQUEST.getCode(), "Bad Parameters, please verify data", ""),
    INVALID_EMAIL("403", "Invalid email, please verify", "email"),
    INVALID_MESSAGE_ID("404", "Invalid Message ID, please verify", "messageId"),
    UNSUPPORTED_OPERATION("501", "Method not supported, please try again", ""),
    USER_CREATED("201", "User created successfully", ""),
    ADAPTER_RESPONSE_NOT_FOUND("404-0", "invalid email, please verify", ""),
    USER_ALREADY_EXISTS("400","El usuario ya está registrado." ,""),
    CAPACITY_CREATED("201", "Capacidad creada exitosamente", ""),
    CAPACITY_INVALID_TECHNOLOGIES("400", "Cada capacidad debe tener entre 3 y 20 tecnologías asociadas.", "tecnologias"),
    CAPACITY_DUPLICATED_TECHNOLOGIES("400", "Las tecnologías asociadas a una capacidad no se pueden repetir.", "tecnologias"),
    CAPACITY_TECHNOLOGY_IDS_REQUIRED("400", "Todas las tecnologías asociadas deben tener id para validación remota.", "tecnologias"),
    CAPACITY_IDS_REQUIRED("400", "Se debe enviar al menos una capacidad para consultar.", "capacidadIds"),
    CAPACITY_TECHNOLOGIES_NOT_FOUND("400", "Algunas tecnologías no existen o no están habilitadas.", "tecnologias"),
    CAPACITY_TECHNOLOGY_ALREADY_ASSIGNED("400", "Una o más tecnologías ya están asociadas a otra capacidad.", "tecnologias");

    private final String code;
    private final String message;
    private final String param;
}