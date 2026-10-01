-- 1) Método de pago: valores fijos en vez de texto libre
UPDATE Ventas
SET metodo_pago = CASE
    WHEN UPPER(LTRIM(RTRIM(metodo_pago))) IN ('DEBITO', 'DÉBITO', 'TARJETA DE DEBITO', 'TARJETA DE DÉBITO') THEN 'DEBITO'
    WHEN UPPER(LTRIM(RTRIM(metodo_pago))) IN ('CREDITO', 'CRÉDITO', 'TARJETA', 'TARJETA DE CREDITO', 'TARJETA DE CRÉDITO') THEN 'CREDITO'
    WHEN UPPER(LTRIM(RTRIM(metodo_pago))) IN ('TRANSFERENCIA') THEN 'TRANSFERENCIA'
    WHEN UPPER(LTRIM(RTRIM(metodo_pago))) IN ('QR', 'MERCADO PAGO', 'MERCADOPAGO') THEN 'QR'
    ELSE 'EFECTIVO'
END;
ALTER TABLE Ventas ADD CONSTRAINT ck_ventas_metodo_pago
    CHECK (metodo_pago IN ('EFECTIVO', 'DEBITO', 'CREDITO', 'TRANSFERENCIA', 'QR'));
GO

-- 2) Código de barras opcional, pero si está cargado no se puede repetir
ALTER TABLE Productos ADD codigo_barras VARCHAR(50) NULL;
GO
CREATE UNIQUE INDEX uq_productos_codigo_barras ON Productos (codigo_barras) WHERE codigo_barras IS NOT NULL;
GO

-- 3) Caja: se abre con un monto inicial, las ventas quedan asociadas a ella
--    y al cerrar se compara el efectivo esperado contra el contado (arqueo).
CREATE TABLE Cajas (
    id_caja             INT IDENTITY(1,1) NOT NULL,
    fecha_apertura      DATETIME2 NOT NULL,
    id_usuario_apertura INT NOT NULL,
    monto_inicial       DECIMAL(12,2) NOT NULL,
    fecha_cierre        DATETIME2 NULL,
    id_usuario_cierre   INT NULL,
    efectivo_esperado   DECIMAL(12,2) NULL,
    efectivo_contado    DECIMAL(12,2) NULL,
    diferencia          DECIMAL(12,2) NULL,
    observaciones       VARCHAR(255) NULL,
    CONSTRAINT pk_id_caja PRIMARY KEY (id_caja),
    CONSTRAINT fk_caja_usuario_apertura FOREIGN KEY (id_usuario_apertura) REFERENCES Usuarios (id_usuario),
    CONSTRAINT fk_caja_usuario_cierre FOREIGN KEY (id_usuario_cierre) REFERENCES Usuarios (id_usuario),
    CONSTRAINT ck_caja_montos CHECK (monto_inicial >= 0 AND (efectivo_contado IS NULL OR efectivo_contado >= 0))
);
GO
-- solo puede haber una caja abierta (sin fecha de cierre) a la vez
CREATE UNIQUE INDEX uq_cajas_una_abierta ON Cajas (fecha_cierre) WHERE fecha_cierre IS NULL;
GO

ALTER TABLE Ventas ADD id_caja INT NULL; -- NULL solo en ventas anteriores a que existiera la caja
GO
ALTER TABLE Ventas ADD CONSTRAINT fk_venta_caja FOREIGN KEY (id_caja) REFERENCES Cajas (id_caja);
CREATE INDEX ix_ventas_caja ON Ventas (id_caja);
