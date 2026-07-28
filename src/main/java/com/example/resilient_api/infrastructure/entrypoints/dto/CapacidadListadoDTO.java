package com.example.resilient_api.infrastructure.entrypoints.dto;

import com.example.resilient_api.infrastructure.adapters.technologyvalidatoradapter.dto.TechnologyValidationResponse;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder(toBuilder = true)
@AllArgsConstructor
@NoArgsConstructor
public class CapacidadListadoDTO {
    private Long id;
    private String nombre;
    private String descripcion;
    private Integer cantidadTecnologias;
    private List<TechnologyValidationResponse> tecnologias;
}