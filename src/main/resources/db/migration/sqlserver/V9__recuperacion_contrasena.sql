-- Recuperación de contraseña sin sesión.
-- Un ADMIN genera un código de un solo uso para un usuario; la contraseña se cambia con ese código.
-- El código se guarda hasheado (BCrypt), vence a las 24 horas y se bloquea después de varios intentos.
ALTER TABLE Usuarios ADD
    codigo_recuperacion         VARCHAR(200) NULL,
    codigo_recuperacion_expira  DATETIME2 NULL,
    codigo_recuperacion_intentos INT NOT NULL DEFAULT 0;
GO
