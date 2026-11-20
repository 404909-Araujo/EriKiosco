-- Costo de los productos y costo de cada renglón vendido, para calcular la ganancia.
-- Solo agrega columnas; NULL significa "costo desconocido".

ALTER TABLE Productos ADD costo DECIMAL(10,2) NULL;
GO
ALTER TABLE Productos ADD CONSTRAINT ck_productos_costo CHECK (costo IS NULL OR costo >= 0);
GO

-- Costo del producto en el momento de la venta (como precio_unitario guarda el precio de ese momento)
ALTER TABLE DetalleVentas ADD costo_unitario DECIMAL(10,2) NULL;
GO

-- Costo actual = precio de la última compra activa de cada producto
UPDATE p SET costo = ultima.precio_unitario
FROM Productos p
CROSS APPLY (
    SELECT TOP 1 dc.precio_unitario
    FROM DetalleCompras dc JOIN Compras c ON c.id_compra = dc.id_compra
    WHERE dc.id_producto = p.id_producto AND c.activo = 1
    ORDER BY c.fecha DESC, dc.id_detalle_compra DESC
) ultima;
GO

-- Ventas anteriores: el costo de la última compra hecha antes de cada venta (si la hubo)
UPDATE d SET costo_unitario = previa.precio_unitario
FROM DetalleVentas d
JOIN Ventas v ON v.id_venta = d.id_venta
CROSS APPLY (
    SELECT TOP 1 dc.precio_unitario
    FROM DetalleCompras dc JOIN Compras c ON c.id_compra = dc.id_compra
    WHERE dc.id_producto = d.id_producto AND c.activo = 1 AND c.fecha <= v.fecha
    ORDER BY c.fecha DESC, dc.id_detalle_compra DESC
) previa;
GO
