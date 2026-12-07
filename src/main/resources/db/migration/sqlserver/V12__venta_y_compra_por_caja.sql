-- Venta y compra por caja: el stock sigue guardándose en unidades sueltas.
-- Cada producto puede definir una única caja (tamaño fijo). Otro tamaño es otro producto.
-- Si no se define, el producto se sigue vendiendo y comprando por unidad.

ALTER TABLE Productos ADD
    unidades_por_caja   INT NULL,
    precio_caja         DECIMAL(10,2) NULL,
    codigo_barras_caja  VARCHAR(50) NULL;
GO
ALTER TABLE Productos ADD CONSTRAINT ck_productos_unidades_caja
    CHECK (unidades_por_caja IS NULL OR unidades_por_caja >= 2);
GO
ALTER TABLE Productos ADD CONSTRAINT ck_productos_precio_caja
    CHECK (precio_caja IS NULL OR precio_caja >= 0);
GO
CREATE UNIQUE INDEX ux_productos_codigo_barras_caja
    ON Productos (codigo_barras_caja) WHERE codigo_barras_caja IS NOT NULL;
GO

-- En cada renglón queda cuántas unidades traía la caja, para devolver bien el stock al anular.
ALTER TABLE DetalleVentas ADD unidades_por_caja INT NULL;
GO
ALTER TABLE DetalleVentas ADD CONSTRAINT ck_detalleventas_unidades_caja
    CHECK (unidades_por_caja IS NULL OR unidades_por_caja >= 2);
GO
ALTER TABLE DetalleCompras ADD unidades_por_caja INT NULL;
GO
ALTER TABLE DetalleCompras ADD CONSTRAINT ck_detallecompras_unidades_caja
    CHECK (unidades_por_caja IS NULL OR unidades_por_caja >= 2);
GO
