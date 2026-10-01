-- Esquema original de EriKiosco, tal como estaba creado a mano antes de usar Flyway.
-- En la base existente esta versión se marca como "baseline" y NO se ejecuta;
-- solo corre cuando se crea una base nueva desde cero.

CREATE TABLE Usuarios (
    id_usuario   INT IDENTITY(1,1) NOT NULL,
    nombre       VARCHAR(60)  NOT NULL,
    rol          VARCHAR(50)  NOT NULL,
    [contraseña] VARCHAR(200) NOT NULL,
    activo       BIT NOT NULL DEFAULT 1,
    CONSTRAINT pk_id_usuario PRIMARY KEY (id_usuario)
);

CREATE TABLE Proveedores (
    id_proveedor INT IDENTITY(1,1) NOT NULL,
    nombre       VARCHAR(50) NOT NULL,
    telefono     VARCHAR(50) NULL,
    email        VARCHAR(50) NULL,
    direccion    VARCHAR(60) NULL,
    activo       BIT NOT NULL DEFAULT 1,
    CONSTRAINT pk_id_proveedor PRIMARY KEY (id_proveedor)
);

CREATE TABLE Productos (
    id_producto  INT IDENTITY(1,1) NOT NULL,
    nombre       VARCHAR(60) NOT NULL,
    categoria    VARCHAR(50) NULL,
    precio       DECIMAL(10,2) NOT NULL,
    stock_actual DECIMAL(10,2) NOT NULL,
    stock_minimo DECIMAL(10,2) NOT NULL,
    id_proveedor INT NOT NULL,
    activo       BIT NULL,
    CONSTRAINT pk_id_producto PRIMARY KEY (id_producto),
    CONSTRAINT fk_id_proveedor FOREIGN KEY (id_proveedor) REFERENCES Proveedores (id_proveedor)
);

CREATE TABLE Ventas (
    id_venta    INT IDENTITY(1,1) NOT NULL,
    fecha       DATETIME2 NOT NULL,
    total       DECIMAL(10,2) NOT NULL,
    metodo_pago VARCHAR(50) NOT NULL,
    id_usuario  INT NULL,
    activo      INT NULL,
    CONSTRAINT pk_id_venta PRIMARY KEY (id_venta),
    CONSTRAINT fk_id_usuario FOREIGN KEY (id_usuario) REFERENCES Usuarios (id_usuario)
);

CREATE TABLE Compras (
    id_compra    INT IDENTITY(1,1) NOT NULL,
    fecha        DATETIME2 NOT NULL,
    id_proveedor INT NOT NULL,
    total        DECIMAL(10,2) NOT NULL,
    id_usuario   INT NULL,
    activo       BIT NOT NULL DEFAULT 1,
    CONSTRAINT pk_id_compra PRIMARY KEY (id_compra),
    CONSTRAINT fk_compra_proveedor FOREIGN KEY (id_proveedor) REFERENCES Proveedores (id_proveedor),
    CONSTRAINT fk_compras_usuarios FOREIGN KEY (id_usuario) REFERENCES Usuarios (id_usuario)
);

CREATE TABLE DetalleVentas (
    id_detalle      INT IDENTITY(1,1) NOT NULL,
    id_venta        INT NOT NULL,
    id_producto     INT NOT NULL,
    cantidad        DECIMAL(10,2) NOT NULL,
    precio_unitario DECIMAL(10,2) NOT NULL,
    total           DECIMAL(10,2) NOT NULL,
    CONSTRAINT pk_id_detalle PRIMARY KEY (id_detalle),
    CONSTRAINT fk_id_venta FOREIGN KEY (id_venta) REFERENCES Ventas (id_venta),
    CONSTRAINT fk_id_producto FOREIGN KEY (id_producto) REFERENCES Productos (id_producto)
);

CREATE TABLE DetalleCompras (
    id_detalle_compra INT IDENTITY(1,1) NOT NULL,
    id_compra         INT NOT NULL,
    id_producto       INT NOT NULL,
    cantidad          DECIMAL(10,2) NOT NULL,
    precio_unitario   DECIMAL(10,2) NOT NULL,
    CONSTRAINT pk_id_detalle_compra PRIMARY KEY (id_detalle_compra),
    CONSTRAINT fk_detalle_compra FOREIGN KEY (id_compra) REFERENCES Compras (id_compra),
    CONSTRAINT fk_detalle_producto FOREIGN KEY (id_producto) REFERENCES Productos (id_producto)
);
