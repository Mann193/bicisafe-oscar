-- Esquema incidentes (dueño: ms-incidentes). PostGIS se instala una vez en la base (infra/db/init.sql).

CREATE TABLE categoria (
    id               UUID PRIMARY KEY,
    codigo           VARCHAR(30) NOT NULL UNIQUE,
    nombre           VARCHAR(60) NOT NULL,
    icono            VARCHAR(40) NOT NULL,
    vigencia_minutos INT         NOT NULL,
    activa           BOOLEAN     NOT NULL DEFAULT TRUE
);

CREATE TABLE incidente (
    id                        UUID PRIMARY KEY,
    categoria_id              UUID                  NOT NULL REFERENCES categoria (id),
    titulo                    VARCHAR(120)          NOT NULL,
    descripcion               VARCHAR(120)          NOT NULL,
    ubicacion_texto           VARCHAR(200)          NOT NULL,
    distrito                  VARCHAR(80),
    ubicacion                 geometry(Point, 4326) NOT NULL,
    foto_ruta                 VARCHAR(300),
    autor_id                  UUID,
    estado                    VARCHAR(20)           NOT NULL,
    confirmaciones            INT                   NOT NULL DEFAULT 1,
    marcas_ya_no_existe       INT                   NOT NULL DEFAULT 0,
    reportes_abuso            INT                   NOT NULL DEFAULT 0,
    fecha_creacion            TIMESTAMPTZ           NOT NULL,
    fecha_ultima_confirmacion TIMESTAMPTZ,
    fecha_expiracion          TIMESTAMPTZ           NOT NULL,
    fecha_cierre              TIMESTAMPTZ,
    version                   BIGINT                NOT NULL DEFAULT 0
);

-- Índice espacial GiST (AD-09) e índices de las consultas frecuentes
CREATE INDEX idx_incidente_ubicacion ON incidente USING GIST (ubicacion);
CREATE INDEX idx_incidente_vigentes ON incidente (estado, fecha_expiracion);
CREATE INDEX idx_incidente_autor ON incidente (autor_id, fecha_creacion);

CREATE TABLE voto (
    id             UUID PRIMARY KEY,
    incidente_id   UUID        NOT NULL REFERENCES incidente (id) ON DELETE CASCADE,
    usuario_id     UUID        NOT NULL,
    tipo           VARCHAR(20) NOT NULL,
    fecha          TIMESTAMPTZ NOT NULL,
    correlacion_id VARCHAR(64),
    CONSTRAINT uq_voto_usuario UNIQUE (incidente_id, usuario_id)
);

CREATE TABLE reporte_abuso (
    id           UUID PRIMARY KEY,
    incidente_id UUID        NOT NULL REFERENCES incidente (id) ON DELETE CASCADE,
    usuario_id   UUID        NOT NULL,
    motivo       VARCHAR(20) NOT NULL,
    comentario   VARCHAR(200),
    fecha        TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_reporte_abuso_usuario UNIQUE (incidente_id, usuario_id)
);

CREATE TABLE parametro (
    clave               VARCHAR(50) PRIMARY KEY,
    valor               INT          NOT NULL,
    descripcion         VARCHAR(200) NOT NULL,
    valor_minimo        INT          NOT NULL,
    valor_maximo        INT          NOT NULL,
    actualizado_por     UUID,
    fecha_actualizacion TIMESTAMPTZ
);

CREATE TABLE cambio_parametro (
    id             UUID PRIMARY KEY,
    clave          VARCHAR(50) NOT NULL REFERENCES parametro (clave),
    valor_anterior INT         NOT NULL,
    valor_nuevo    INT         NOT NULL,
    usuario_id     UUID        NOT NULL,
    fecha          TIMESTAMPTZ NOT NULL
);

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

-- Datos iniciales: categorías de HU-11 y parámetros comunitarios de HU-18
INSERT INTO categoria (id, codigo, nombre, icono, vigencia_minutos) VALUES
    ('7f0c6a1e-1b7a-4c3a-9a11-000000000001', 'BACHE', 'Bache', 'circle-dot', 120),
    ('7f0c6a1e-1b7a-4c3a-9a11-000000000002', 'OBRAS', 'Obra', 'construction', 120),
    ('7f0c6a1e-1b7a-4c3a-9a11-000000000003', 'BLOQUEO', 'Bloqueo de la vía', 'ban', 120),
    ('7f0c6a1e-1b7a-4c3a-9a11-000000000004', 'ILUMINACION', 'Vía sin iluminación', 'lightbulb-off', 120),
    ('7f0c6a1e-1b7a-4c3a-9a11-000000000005', 'OTRO', 'Otro', 'alert-triangle', 120);

INSERT INTO parametro (clave, valor, descripcion, valor_minimo, valor_maximo) VALUES
    ('umbral_confirmacion', 3, 'Confirmaciones para pasar a Confirmado (incluye la del autor)', 2, 20),
    ('umbral_resolucion', 3, 'Marcas «ya no existe» para pasar a Resuelto', 1, 20),
    ('umbral_abuso', 3, 'Reportes de abuso para pasar a Inválido', 1, 20),
    ('vigencia_confirmado_min', 360, 'Minutos de vigencia desde la última confirmación', 30, 2880),
    ('limite_reportes_diarios', 10, 'Reportes por usuario y día', 1, 100),
    ('radio_duplicado_m', 50, 'Radio en metros para detectar un reporte duplicado', 0, 500),
    ('radio_ruta_m', 150, 'Radio en metros para incidentes cercanos a una ruta', 50, 1000),
    ('puntos_confirmado', 2, 'Puntos de reputación para el autor de un reporte confirmado', 0, 10);
