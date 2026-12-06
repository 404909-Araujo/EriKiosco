-- Forma de pago de las compras: solo el efectivo de la caja genera un egreso.
-- Las compras viejas que tienen un movimiento de caja asociado se marcan como pagadas con la caja.

ALTER TABLE Compras ADD forma_pago VARCHAR(20) NOT NULL
    CONSTRAINT df_compras_forma_pago DEFAULT 'OTRO';
GO
ALTER TABLE Compras ADD CONSTRAINT ck_compras_forma_pago
    CHECK (forma_pago IN ('EFECTIVO_CAJA', 'TRANSFERENCIA', 'OTRO'));
GO
UPDATE Compras SET forma_pago = 'EFECTIVO_CAJA' WHERE id_movimiento_caja IS NOT NULL;
GO

-- Promociones que terminan cuando se agota el stock (aunque no tengan fecha de fin).
ALTER TABLE Promociones ADD corta_al_agotar_stock BIT NOT NULL
    CONSTRAINT df_promociones_corta_stock DEFAULT 0;
GO
