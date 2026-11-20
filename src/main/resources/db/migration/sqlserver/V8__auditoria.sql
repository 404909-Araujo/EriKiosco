-- Registro de acciones sensibles: anulaciones, correcciones de arqueo, cambios de precio, usuarios.
CREATE TABLE Auditoria (
    id_auditoria INT IDENTITY(1,1) NOT NULL,
    fecha        DATETIME2 NOT NULL,
    id_usuario   INT NULL,            -- NULL = acción del sistema
    accion       VARCHAR(40) NOT NULL,
    entidad      VARCHAR(30) NOT NULL,
    id_entidad   INT NULL,
    detalle      VARCHAR(500) NOT NULL,
    CONSTRAINT pk_id_auditoria PRIMARY KEY (id_auditoria),
    CONSTRAINT fk_auditoria_usuario FOREIGN KEY (id_usuario) REFERENCES Usuarios (id_usuario)
);
GO
CREATE INDEX ix_auditoria_fecha ON Auditoria (fecha DESC);
GO
