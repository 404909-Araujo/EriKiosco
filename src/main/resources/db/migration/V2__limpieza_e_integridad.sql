-- Limpieza de lo que dejó Hibernate (ddl-auto=update) y reglas de integridad que faltaban.
-- Funciona tanto sobre la base existente como sobre una creada desde V1.

-- 1) Tablas duplicadas que Hibernate creó con otro nombre (estaban vacías)
IF OBJECT_ID('dbo.detalle_ventas', 'U') IS NOT NULL DROP TABLE dbo.detalle_ventas;
IF OBJECT_ID('dbo.detalle_compras', 'U') IS NOT NULL DROP TABLE dbo.detalle_compras;
GO

-- 2) Claves foráneas repetidas que generó Hibernate (ya existían las mismas con nombre propio)
IF OBJECT_ID('dbo.FKsfjim1druo8tc28uvbb799tc4', 'F') IS NOT NULL ALTER TABLE Compras   DROP CONSTRAINT FKsfjim1druo8tc28uvbb799tc4;
IF OBJECT_ID('dbo.FKkypgd762ocsq30thp7sxxhd20', 'F') IS NOT NULL ALTER TABLE Compras   DROP CONSTRAINT FKkypgd762ocsq30thp7sxxhd20;
IF OBJECT_ID('dbo.FK146wfsn2op2nvbfuxae33xbim', 'F') IS NOT NULL ALTER TABLE Productos DROP CONSTRAINT FK146wfsn2op2nvbfuxae33xbim;
IF OBJECT_ID('dbo.FKngvsjlvvv240ohesoj9e87s3h', 'F') IS NOT NULL ALTER TABLE Ventas    DROP CONSTRAINT FKngvsjlvvv240ohesoj9e87s3h;
GO

-- 3) Datos viejos con NULL donde ahora no se permite
UPDATE Productos SET activo = 1 WHERE activo IS NULL;
UPDATE Productos SET categoria = 'General' WHERE categoria IS NULL;
UPDATE Ventas SET activo = 1 WHERE activo IS NULL;
GO

-- 4) Productos: activo obligatorio (por defecto 1) y categoría obligatoria
ALTER TABLE Productos ALTER COLUMN activo BIT NOT NULL;
ALTER TABLE Productos ADD CONSTRAINT df_productos_activo DEFAULT 1 FOR activo;
ALTER TABLE Productos ALTER COLUMN categoria VARCHAR(60) NOT NULL;
GO

-- 5) Ventas: activo pasa de INT a BIT como en el resto de las tablas
ALTER TABLE Ventas ALTER COLUMN activo BIT NOT NULL;
ALTER TABLE Ventas ADD CONSTRAINT df_ventas_activo DEFAULT 1 FOR activo;
GO

-- 6) Toda venta y compra la registra un usuario
ALTER TABLE Ventas  ALTER COLUMN id_usuario INT NOT NULL;
ALTER TABLE Compras ALTER COLUMN id_usuario INT NOT NULL;
GO

-- 7) Totales con más margen que los precios unitarios
ALTER TABLE Ventas        ALTER COLUMN total DECIMAL(12,2) NOT NULL;
ALTER TABLE Compras       ALTER COLUMN total DECIMAL(12,2) NOT NULL;
ALTER TABLE DetalleVentas ALTER COLUMN total DECIMAL(12,2) NOT NULL;
ALTER TABLE Proveedores   ALTER COLUMN nombre VARCHAR(60) NOT NULL;
GO

-- 8) Reglas de integridad
ALTER TABLE Usuarios ADD CONSTRAINT uq_usuarios_nombre UNIQUE (nombre);
ALTER TABLE Productos ADD CONSTRAINT ck_productos_precio CHECK (precio >= 0);
ALTER TABLE Productos ADD CONSTRAINT ck_productos_stock  CHECK (stock_actual >= 0 AND stock_minimo >= 0);
ALTER TABLE DetalleVentas  ADD CONSTRAINT ck_detalleventas_cantidad  CHECK (cantidad > 0 AND precio_unitario >= 0);
ALTER TABLE DetalleCompras ADD CONSTRAINT ck_detallecompras_cantidad CHECK (cantidad > 0 AND precio_unitario >= 0);
GO

-- 9) Índices para las búsquedas frecuentes (por fecha y detalles de cada operación)
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'ix_ventas_fecha')
    CREATE INDEX ix_ventas_fecha ON Ventas (fecha);
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'ix_compras_fecha')
    CREATE INDEX ix_compras_fecha ON Compras (fecha);
CREATE INDEX ix_detalleventas_venta   ON DetalleVentas (id_venta);
CREATE INDEX ix_detallecompras_compra ON DetalleCompras (id_compra);
