-- Bajas de stock sin venta: consumo propio, rotura/merma, vencimiento u otro motivo.
-- No mueven la caja: el valor queda solo como información, calculado al costo del producto.

CREATE TABLE AjustesStock (
    id_ajuste_stock INT IDENTITY(1,1) NOT NULL,
    fecha            DATETIME2 NOT NULL,
    id_producto      INT NOT NULL,
    cantidad         DECIMAL(10,2) NOT NULL,
    motivo           VARCHAR(20) NOT NULL,
    detalle          VARCHAR(200) NULL,
    costo_unitario   DECIMAL(10,2) NULL,
    valor_total      DECIMAL(12,2) NULL,
    id_usuario       INT NOT NULL,
    activo           BIT NOT NULL CONSTRAINT df_ajustes_stock_activo DEFAULT 1,
    CONSTRAINT pk_ajustes_stock PRIMARY KEY (id_ajuste_stock),
    CONSTRAINT fk_ajuste_stock_producto FOREIGN KEY (id_producto) REFERENCES Productos (id_producto),
    CONSTRAINT fk_ajuste_stock_usuario FOREIGN KEY (id_usuario) REFERENCES Usuarios (id_usuario),
    CONSTRAINT ck_ajustes_stock_cantidad CHECK (cantidad > 0),
    CONSTRAINT ck_ajustes_stock_valor CHECK (valor_total IS NULL OR valor_total >= 0),
    CONSTRAINT ck_ajustes_stock_motivo CHECK (motivo IN ('CONSUMO_PROPIO', 'ROTURA', 'VENCIMIENTO', 'OTRO'))
);
GO

CREATE INDEX ix_ajustes_stock_fecha ON AjustesStock (fecha);
GO
