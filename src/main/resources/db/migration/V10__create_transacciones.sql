CREATE TABLE transacciones (
    id                    BIGSERIAL     PRIMARY KEY,
    cuenta_id             INTEGER       NOT NULL REFERENCES cuentas (id),
    clave_idempotencia    VARCHAR(64)   NOT NULL,
    upc                   VARCHAR(32)   NOT NULL,
    id_servicio           INTEGER       NOT NULL,
    id_producto           INTEGER       NOT NULL,
    telefono              VARCHAR(20)   NOT NULL,
    referencia            VARCHAR(100),
    monto                 NUMERIC(14,2) NOT NULL,
    hora_local            CHAR(14)      NOT NULL,
    estado                VARCHAR(20)   NOT NULL,
    codigo_respuesta      VARCHAR(4),
    num_autorizacion      VARCHAR(60),
    id_tx_proveedor       BIGINT,
    intentos_conciliacion SMALLINT      NOT NULL DEFAULT 0,
    fecha_envio           TIMESTAMP,
    fecha_creacion        TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_actualizacion   TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_transacciones_upc UNIQUE (upc),
    CONSTRAINT uq_transacciones_cuenta_clave UNIQUE (cuenta_id, clave_idempotencia),
    CONSTRAINT ck_transacciones_monto CHECK (monto > 0),
    CONSTRAINT ck_transacciones_estado
        CHECK (estado IN ('PENDIENTE', 'PROCESADA', 'FALLIDA', 'INCIERTA'))
);

CREATE INDEX idx_transacciones_cuenta ON transacciones (cuenta_id);
CREATE INDEX idx_transacciones_pendientes ON transacciones (estado, fecha_envio)
    WHERE estado IN ('PENDIENTE', 'INCIERTA');

ALTER TABLE cuentas ADD CONSTRAINT ck_cuentas_saldo_no_negativo CHECK (saldo >= 0);