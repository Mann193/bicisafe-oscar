-- Esquema usuarios (dueño: ms-usuarios). Datos personales solo aquí (R5 del DAS).

CREATE TABLE usuario (
    id                 UUID PRIMARY KEY,
    correo             VARCHAR(255) NOT NULL UNIQUE,
    hash_password      VARCHAR(255) NOT NULL,
    nombre             VARCHAR(120) NOT NULL,
    rol                VARCHAR(20)  NOT NULL,
    estado             VARCHAR(30)  NOT NULL,
    reputacion         INT          NOT NULL DEFAULT 15 CHECK (reputacion BETWEEN 0 AND 20),
    fecha_registro     TIMESTAMPTZ  NOT NULL,
    fecha_verificacion TIMESTAMPTZ
);

CREATE TABLE token_verificacion (
    id               UUID PRIMARY KEY,
    token            VARCHAR(36) NOT NULL UNIQUE,
    usuario_id       UUID        NOT NULL REFERENCES usuario (id) ON DELETE CASCADE,
    fecha_expiracion TIMESTAMPTZ NOT NULL,
    fecha_uso        TIMESTAMPTZ
);
CREATE INDEX idx_token_verificacion_usuario ON token_verificacion (usuario_id);

CREATE TABLE token_recuperacion (
    id               UUID PRIMARY KEY,
    token            VARCHAR(36) NOT NULL UNIQUE,
    usuario_id       UUID        NOT NULL REFERENCES usuario (id) ON DELETE CASCADE,
    fecha_expiracion TIMESTAMPTZ NOT NULL,
    fecha_uso        TIMESTAMPTZ
);
CREATE INDEX idx_token_recuperacion_usuario ON token_recuperacion (usuario_id);

-- Outbox transaccional (AD-04)
CREATE TABLE evento_outbox (
    id              UUID PRIMARY KEY,
    tipo            VARCHAR(60)  NOT NULL,
    destino         VARCHAR(40)  NOT NULL,
    datos           TEXT         NOT NULL,
    estado          VARCHAR(15)  NOT NULL,
    intentos        INT          NOT NULL DEFAULT 0,
    proximo_intento TIMESTAMPTZ  NOT NULL,
    fecha_creacion  TIMESTAMPTZ  NOT NULL,
    fecha_envio     TIMESTAMPTZ,
    ultimo_error    VARCHAR(300)
);
CREATE INDEX idx_outbox_pendientes ON evento_outbox (estado, proximo_intento);

-- Receptor idempotente
CREATE TABLE evento_recibido (
    id              UUID PRIMARY KEY,
    tipo            VARCHAR(60) NOT NULL,
    fecha_recepcion TIMESTAMPTZ NOT NULL
);
