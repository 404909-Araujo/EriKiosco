-- Promociones: un combo de productos (con sus cantidades) que se vende a un precio fijo.
CREATE TABLE Promociones (
    id_promocion INT IDENTITY(1,1) NOT NULL,
    nombre       VARCHAR(60) NOT NULL,
    precio       DECIMAL(10,2) NOT NULL,
    fecha_desde  DATE NULL,           -- NULL = sin límite
    fecha_hasta  DATE NULL,           -- NULL = sin límite (inclusive)
    activo       BIT NOT NULL CONSTRAINT df_promociones_activo DEFAULT 1,
    CONSTRAINT pk_id_promocion PRIMARY KEY (id_promocion),
    CONSTRAINT uq_promociones_nombre UNIQUE (nombre),
    CONSTRAINT ck_promociones_precio CHECK (precio > 0),
    CONSTRAINT ck_promociones_fechas CHECK (fecha_desde IS NULL OR fecha_hasta IS NULL OR fecha_desde <= fecha_hasta)
);
GO

CREATE TABLE PromocionProductos (
    id_promocion_producto INT IDENTITY(1,1) NOT NULL,
    id_promocion          INT NOT NULL,
    id_producto           INT NOT NULL,
    cantidad              DECIMAL(10,2) NOT NULL,
    CONSTRAINT pk_id_promocion_producto PRIMARY KEY (id_promocion_producto),
    CONSTRAINT fk_promoproducto_promocion FOREIGN KEY (id_promocion) REFERENCES Promociones (id_promocion),
    CONSTRAINT fk_promoproducto_producto FOREIGN KEY (id_producto) REFERENCES Productos (id_producto),
    CONSTRAINT uq_promoproducto UNIQUE (id_promocion, id_producto),
    CONSTRAINT ck_promoproducto_cantidad CHECK (cantidad > 0)
);
GO

-- Cada renglón de una venta sabe si salió como parte de una promoción
ALTER TABLE DetalleVentas ADD id_promocion INT NULL;
GO
ALTER TABLE DetalleVentas ADD CONSTRAINT fk_detalleventa_promocion FOREIGN KEY (id_promocion) REFERENCES Promociones (id_promocion);
