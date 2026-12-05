-- Esquema alertas (dueño: ms-alertas).

CREATE TABLE ruta_guardada (
    id              UUID PRIMARY KEY,
    usuario_id      UUID                       NOT NULL,
    nombre          VARCHAR(100)               NOT NULL,
    origen_nombre   VARCHAR(200),
    destino_nombre  VARCHAR(200),
    distancia_km    DOUBLE PRECISION           NOT NULL,
    duracion_min    BIGINT                     NOT NULL,
    trazado         geometry(LineString, 4326) NOT NULL,
    alertas_activas BOOLEAN                    NOT NULL DEFAULT TRUE,
    fecha_creacion  TIMESTAMPTZ                NOT NULL
);
CREATE INDEX idx_ruta_guardada_usuario ON ruta_guardada (usuario_id);
CREATE INDEX idx_ruta_guardada_trazado ON ruta_guardada USING GIST (trazado);

-- Contacto para enviar correos (llega por eventos de ms-usuarios)
CREATE TABLE destinatario (
    usuario_id          UUID PRIMARY KEY,
    correo              VARCHAR(255) NOT NULL,
    nombre              VARCHAR(120) NOT NULL,
    fecha_actualizacion TIMESTAMPTZ  NOT NULL
);

CREATE TABLE alerta_enviada (
    id           UUID PRIMARY KEY,
    incidente_id UUID        NOT NULL,
    ruta_id      UUID        NOT NULL,
    usuario_id   UUID        NOT NULL,
    fecha        TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_alerta_incidente_ruta UNIQUE (incidente_id, ruta_id)
);

-- Receptor idempotente (AD-04)
CREATE TABLE evento_recibido (
    id              UUID PRIMARY KEY,
    tipo            VARCHAR(60) NOT NULL,
    emisor          VARCHAR(40) NOT NULL,
    fecha_recepcion TIMESTAMPTZ NOT NULL
);
