CREATE TABLE IF NOT EXISTS capacidad (
    id BIGSERIAL PRIMARY KEY,
    nombre VARCHAR(50) NOT NULL UNIQUE,
    descripcion VARCHAR(90) NOT NULL
);

CREATE TABLE IF NOT EXISTS capacidad_tecnologia (
   capacidad_id BIGINT NOT NULL,
   tecnologia_id BIGINT NOT NULL,

   CONSTRAINT uk_capacidad_tecnologia UNIQUE (capacidad_id, tecnologia_id),
    CONSTRAINT uk_capacidad_tecnologia_unique_technology UNIQUE (tecnologia_id),
   CONSTRAINT fk_capacidad FOREIGN KEY (capacidad_id) REFERENCES capacidad(id) ON DELETE CASCADE
);