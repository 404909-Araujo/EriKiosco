-- Recuperación de contraseña sin sesión (equivalente a V9 de SQL Server).
-- Un ADMIN genera un código de un solo uso para un usuario; la contraseña se cambia con ese código.
-- El código se guarda hasheado (BCrypt), vence a las 24 horas y se bloquea después de varios intentos.
ALTER TABLE usuarios ADD COLUMN codigo_recuperacion VARCHAR(200);
ALTER TABLE usuarios ADD COLUMN codigo_recuperacion_expira TIMESTAMP;
ALTER TABLE usuarios ADD COLUMN codigo_recuperacion_intentos INT NOT NULL DEFAULT 0;
