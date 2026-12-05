-- HU-12: la confirmación de un usuario con reputación máxima cuenta doble.
ALTER TABLE voto ADD COLUMN peso INT NOT NULL DEFAULT 1;

-- HU-15: un confirmado vence a (vigencia de su categoría × factor) de la última confirmación.
-- Con la vigencia de 2 h de las categorías iniciales y factor 3 se mantienen las 6 h.
DELETE FROM cambio_parametro WHERE clave = 'vigencia_confirmado_min';
DELETE FROM parametro WHERE clave = 'vigencia_confirmado_min';

INSERT INTO parametro (clave, valor, descripcion, valor_minimo, valor_maximo) VALUES
    ('factor_vigencia_confirmado', 3, 'Un confirmado vence a (vigencia de su categoría × este factor) de la última confirmación', 1, 10),
    ('reputacion_voto_doble', 20, 'Reputación desde la que una confirmación cuenta doble', 10, 20),
    ('ventana_duplicado_h', 24, 'Horas en las que se rechaza un reporte duplicado de la misma categoría', 1, 72);
