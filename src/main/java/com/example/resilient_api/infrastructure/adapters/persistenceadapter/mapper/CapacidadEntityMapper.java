package com.example.resilient_api.infrastructure.adapters.persistenceadapter.mapper;

import com.example.resilient_api.domain.model.Capacidad;
import com.example.resilient_api.infrastructure.adapters.persistenceadapter.entity.CapacidadEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface CapacidadEntityMapper {
    @Mapping(source = "id", target = "id")
    @Mapping(source = "nombre", target = "nombre")
    @Mapping(source = "descripcion", target = "descripcion")
    Capacidad toModel(CapacidadEntity entity);

    @Mapping(target = "id", ignore = true)
    CapacidadEntity toEntity(Capacidad capacidad);
}