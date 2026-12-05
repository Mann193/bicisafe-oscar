-- =====================================================================
-- BiciSafe Lima: una base PostgreSQL con un esquema y un rol por servicio (AD-03).
-- Se ejecuta una vez como superusuario (docker-compose lo hace solo; en Supabase,
-- desde el editor SQL). Cada servicio entra con su rol y solo ve su esquema.
-- ms-rutas no tiene base de datos.
-- Las contraseñas de abajo son solo para desarrollo: en Supabase usa otras.
-- =====================================================================

-- En Supabase PostGIS se habilita en el esquema «extensions» (Database > Extensions);
-- en docker-compose queda en «public». Las dos variantes funcionan con este script.
CREATE EXTENSION IF NOT EXISTS postgis;

DO $$
BEGIN
    IF NOT EXISTS (SELECT FROM pg_roles WHERE rolname = 'ms_usuarios') THEN
        CREATE ROLE ms_usuarios LOGIN PASSWORD 'ms_usuarios';
    END IF;
    IF NOT EXISTS (SELECT FROM pg_roles WHERE rolname = 'ms_incidentes') THEN
        CREATE ROLE ms_incidentes LOGIN PASSWORD 'ms_incidentes';
    END IF;
    IF NOT EXISTS (SELECT FROM pg_roles WHERE rolname = 'ms_alertas') THEN
        CREATE ROLE ms_alertas LOGIN PASSWORD 'ms_alertas';
    END IF;
END
$$;

CREATE SCHEMA IF NOT EXISTS usuarios AUTHORIZATION ms_usuarios;
CREATE SCHEMA IF NOT EXISTS incidentes AUTHORIZATION ms_incidentes;
CREATE SCHEMA IF NOT EXISTS alertas AUTHORIZATION ms_alertas;

-- Ningún rol puede crear objetos en public ni usar el esquema de otro servicio.
REVOKE CREATE ON SCHEMA public FROM PUBLIC;
REVOKE ALL ON SCHEMA usuarios FROM PUBLIC;
REVOKE ALL ON SCHEMA incidentes FROM PUBLIC;
REVOKE ALL ON SCHEMA alertas FROM PUBLIC;

-- Los tipos y funciones de PostGIS viven en public: los servicios con datos geográficos
-- solo necesitan usarlos.
GRANT USAGE ON SCHEMA public TO ms_incidentes, ms_alertas;
DO $$
BEGIN
    IF EXISTS (SELECT FROM pg_namespace WHERE nspname = 'extensions') THEN
        GRANT USAGE ON SCHEMA extensions TO ms_incidentes, ms_alertas;
    END IF;
END
$$;

ALTER ROLE ms_usuarios SET search_path = usuarios;
ALTER ROLE ms_incidentes SET search_path = incidentes, public, extensions;
ALTER ROLE ms_alertas SET search_path = alertas, public, extensions;
