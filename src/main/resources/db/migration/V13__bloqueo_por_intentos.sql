ALTER TABLE usuarios
    ADD COLUMN intentos_fallidos SMALLINT NOT NULL DEFAULT 0,
    ADD COLUMN bloqueado_hasta TIMESTAMP;