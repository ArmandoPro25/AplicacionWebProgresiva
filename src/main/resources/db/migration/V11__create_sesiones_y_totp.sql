ALTER TABLE usuarios
    ADD COLUMN totp_secreto VARCHAR(128),
    ADD COLUMN totp_activo  BOOLEAN NOT NULL DEFAULT FALSE;

CREATE TABLE sesiones (
    id                BIGSERIAL    PRIMARY KEY,
    usuario_id        INTEGER      NOT NULL REFERENCES usuarios (id),
    jti               VARCHAR(36)  NOT NULL,
    plataforma        VARCHAR(10)  NOT NULL,
    activa            BOOLEAN      NOT NULL DEFAULT TRUE,
    fecha_creacion    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_expiracion  TIMESTAMP    NOT NULL,
    fecha_cierre      TIMESTAMP,
    CONSTRAINT uq_sesiones_jti UNIQUE (jti),
    CONSTRAINT ck_sesiones_plataforma CHECK (plataforma IN ('WEB', 'MOVIL'))
);

-- Garantiza a nivel de base de datos una sola sesión activa por usuario
CREATE UNIQUE INDEX uq_sesion_activa_por_usuario ON sesiones (usuario_id) WHERE activa;