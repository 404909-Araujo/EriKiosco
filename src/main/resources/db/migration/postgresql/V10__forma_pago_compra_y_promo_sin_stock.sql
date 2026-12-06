-- Forma de pago de las compras: solo el efectivo de la caja genera un egreso.
-- Las compras viejas que tienen un movimiento de caja asociado se marcan como pagadas con la caja.

ALTER TABLE compras ADD COLUMN forma_pago VARCHAR(20) NOT NULL DEFAULT 'OTRO';
ALTER TABLE compras ADD CONSTRAINT ck_compras_forma_pago
    CHECK (forma_pago IN ('EFECTIVO_CAJA', 'TRANSFERENCIA', 'OTRO'));

UPDATE compras SET forma_pago = 'EFECTIVO_CAJA' WHERE id_movimiento_caja IS NOT NULL;

-- Promociones que terminan cuando se agota el stock (aunque no tengan fecha de fin).
ALTER TABLE promociones ADD COLUMN corta_al_agotar_stock BOOLEAN NOT NULL DEFAULT FALSE;
