-- Los roles pasan a ser un valor fijo: ADMIN (gestiona todo) o CAJERO (vende y consulta).
-- Los roles de texto libre que había se convierten así:
--   'Developer' / cualquier variante de 'admin'  -> ADMIN
--   el resto                                       -> CAJERO
UPDATE Usuarios
SET rol = CASE
    WHEN UPPER(rol) IN ('DEVELOPER', 'ADMIN', 'ADMINISTRADOR') THEN 'ADMIN'
    ELSE 'CAJERO'
END;

ALTER TABLE Usuarios ADD CONSTRAINT ck_usuarios_rol CHECK (rol IN ('ADMIN', 'CAJERO'));
