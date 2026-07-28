package com.example.resilient_api.infrastructure.entrypoints.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder(toBuilder = true)
@AllArgsConstructor
@NoArgsConstructor
public class CapacidadPageDTO {
    private List<CapacidadListadoDTO> content;
    private long page;
    private long size;
    private long totalElements;
    private long totalPages;
}