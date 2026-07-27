package com.example.resilient_api.domain.model;

import java.util.List;

public record Capacidad(Long id, String nombre, String descripcion, List<Long> tecnologias) {
}