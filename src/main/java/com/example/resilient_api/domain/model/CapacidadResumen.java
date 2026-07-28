package com.example.resilient_api.domain.model;

import java.util.List;

public record CapacidadResumen(Long id, String nombre, String descripcion, Integer cantidadTecnologias, List<TechnologyInfo> tecnologias) {
}