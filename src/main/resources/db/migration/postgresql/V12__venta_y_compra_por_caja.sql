-- Venta y compra por caja: el stock sigue guardándose en unidades sueltas.
-- Cada producto puede definir una única caja (tamaño fijo). Otro tamaño es otro producto.
-- Si no se define, el producto se sigue vendiendo y comprando por unidad.

ALTER TABLE productos
    ADD COLUMN unidades_por_caja  INTEGER,
    ADD COLUMN precio_caja        NUMERIC(10,2),
    ADD COLUMN codigo_barras_caja VARCHAR(50);

ALTER TABLE productos ADD CONSTRAINT ck_productos_unidades_caja
    CHECK (unidades_por_caja IS NULL OR unidades_por_caja >= 2);
ALTER TABLE productos ADD CONSTRAINT ck_productos_precio_caja
    CHECK (precio_caja IS NULL OR precio_caja >= 0);

CREATE UNIQUE INDEX ux_productos_codigo_barras_caja
    ON productos (codigo_barras_caja) WHERE codigo_barras_caja IS NOT NULL;

-- En cada renglón queda cuántas unidades traía la caja, para devolver bien el stock al anular.
ALTER TABLE detalleventas ADD COLUMN unidades_por_caja INTEGER;
ALTER TABLE detalleventas ADD CONSTRAINT ck_detalleventas_unidades_caja
    CHECK (unidades_por_caja IS NULL OR unidades_por_caja >= 2);

ALTER TABLE detallecompras ADD COLUMN unidades_por_caja INTEGER;
ALTER TABLE detallecompras ADD CONSTRAINT ck_detallecompras_unidades_caja
    CHECK (unidades_por_caja IS NULL OR unidades_por_caja >= 2);
