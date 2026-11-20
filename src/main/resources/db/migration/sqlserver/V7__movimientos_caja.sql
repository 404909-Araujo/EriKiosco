-- Plata que entra o sale de la caja sin ser una venta: pagos a proveedores, retiros, cambio que se agrega.
CREATE TABLE MovimientosCaja (
    id_movimiento INT IDENTITY(1,1) NOT NULL,
    id_caja       INT NOT NULL,
    fecha         DATETIME2 NOT NULL,
    tipo          VARCHAR(10) NOT NULL,
    monto         DECIMAL(12,2) NOT NULL,
    motivo        VARCHAR(120) NOT NULL,
    id_usuario    INT NOT NULL,
    activo        BIT NOT NULL CONSTRAINT df_movimientos_activo DEFAULT 1,
    CONSTRAINT pk_id_movimiento PRIMARY KEY (id_movimiento),
    CONSTRAINT fk_movimiento_caja FOREIGN KEY (id_caja) REFERENCES Cajas (id_caja),
    CONSTRAINT fk_movimiento_usuario FOREIGN KEY (id_usuario) REFERENCES Usuarios (id_usuario),
    CONSTRAINT ck_movimiento_tipo CHECK (tipo IN ('INGRESO', 'EGRESO')),
    CONSTRAINT ck_movimiento_monto CHECK (monto > 0)
);
GO
CREATE INDEX ix_movimientos_caja ON MovimientosCaja (id_caja);
GO

-- Una compra pagada con el efectivo de la caja queda unida a su egreso
ALTER TABLE Compras ADD id_movimiento_caja INT NULL;
GO
ALTER TABLE Compras ADD CONSTRAINT fk_compra_movimiento FOREIGN KEY (id_movimiento_caja) REFERENCES MovimientosCaja (id_movimiento);
GO
