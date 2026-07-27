package com.example.resilient_api.infrastructure.adapters.persistenceadapter.entity;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

@Table(name = "capacidad")
@Getter
@Setter
@RequiredArgsConstructor
public class CapacidadEntity {
    @Id
    private Long id;
    private String nombre;
    private String descripcion;
}