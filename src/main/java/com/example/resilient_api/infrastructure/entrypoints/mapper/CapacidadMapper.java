package com.example.resilient_api.infrastructure.entrypoints.mapper;

import com.example.resilient_api.domain.model.Capacidad;
import com.example.resilient_api.infrastructure.entrypoints.dto.CapacidadDTO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface CapacidadMapper {
    @Mapping(target = "id", ignore = true)
    Capacidad capacidadDTOToCapacidad(CapacidadDTO capacidadDTO);

    CapacidadDTO capacidadToCapacidadDTO(Capacidad capacidad);
}