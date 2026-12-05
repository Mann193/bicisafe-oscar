# BiciSafe Lima

Plataforma web de rutas seguras y alertas para ciclistas urbanos de Lima Metropolitana.
Combina un planificador de rutas en bicicleta con un mapa colaborativo de incidentes que la
propia comunidad reporta, confirma, da por resueltos o denuncia como falsos.

La arquitectura sigue el plan de gestión de arquitectura del informe (sección 4.3): una SPA,
un **API Gateway** y **cuatro microservicios**, cada uno dueño de su esquema de base de datos.
Los diagramas C4 y las decisiones (AD-01 a AD-13) están en [`docs/arquitectura`](docs/arquitectura),
y el contrato OpenAPI de cada servicio en [`docs/api`](docs/api).

| Contenedor | Puerto local | Épicas | Datos |
|---|---|---|---|
| `frontend` (React 18, Vite, Leaflet) | 3000 | todas | ninguno (solo guarda el JWT en el navegador) |
| `services/gateway` (Spring Cloud Gateway) | 8080 | — | ninguno |
| `services/ms-usuarios` | 8081 | E1 usuarios y perfiles | esquema `usuarios` |
| `services/ms-rutas` | 8082 | E2 planificación de rutas | solo caché en memoria |
| `services/ms-incidentes` | 8083 | E3 reporte y validación + E5 parámetros | esquema `incidentes` (PostGIS) |
| `services/ms-alertas` | 8084 | E4 rutas guardadas y alertas | esquema `alertas` (PostGIS) |

## Estructura del monorepositorio (Figura 4 del DAS)

```
bicisafe/
├─ services/
│  ├─ gateway/          config/ (seguridad, CORS)  filtro/ (correlación, límite de peticiones)
│  ├─ ms-usuarios/      controller/ service/ repository/ domain/ dto/ seguridad/ evento/
│  ├─ ms-rutas/         controller/ service/ dto/ domain/ config/ integracion/{ors,incidentes}
│  ├─ ms-incidentes/    controller/ service/ validacion/ scheduler/ admin/ repository/
│  │                    domain/ dto/ evento/ integracion/storage/ config/
│  └─ ms-alertas/       controller/ service/ repository/ domain/ dto/ evento/ integracion/correo/
├─ libs/bicisafe-commons/   solo código técnico: JWT, correlación, errores, tokens de servicio
├─ frontend/                SPA; src/services/api.ts usa una sola URL base (el API Gateway)
├─ docs/arquitectura/       diagramas C4 (DOT) y ADR
├─ docs/api/                una especificación OpenAPI por servicio
├─ infra/db/init.sql        esquemas y roles por servicio (AD-03)
├─ docker-compose.yml       todos los servicios y PostgreSQL en local
├─ render.yaml              los cinco Web Services gratuitos de Render
├─ .github/workflows/       un pipeline por servicio (filtros de ruta) + calentamiento
└─ pom.xml                  POM padre con los módulos
```

Cada servicio tiene su `Dockerfile`, sus migraciones Flyway y sus pruebas. Ningún servicio
declara como dependencia el módulo de otro: se comunican solo por HTTP.

## Ejecutar en local

Requisitos: Java 21, Node.js 20 y Docker.

```bash
cp .env.example .env            # opcional: ORS_API_KEY, MAIL_*, credenciales del administrador
docker compose up --build       # PostgreSQL + PostGIS, gateway y los cuatro microservicios
cd frontend && npm install && npm run dev   # SPA en http://localhost:3000
```

Sin `JWT_CLAVE_PRIVADA/PUBLICA`, ms-usuarios genera un par de claves temporal y los demás
servicios leen la clave pública de `GET /api/v1/auth/jwks`. Sin credenciales de Gmail, los
correos se escriben en el log de ms-alertas; sin Supabase, las fotos se guardan en un volumen local.

Para levantar solo una parte: `docker compose up postgres ms-incidentes`.

## Pruebas

```bash
./mvnw verify                                  # todos los servicios
./mvnw -pl services/ms-incidentes -am verify   # un servicio
BICISAFE_PRUEBAS_BD=true ./mvnw verify         # incluye integración con PostGIS (requiere la BD de docker compose)
cd frontend && npm test
```

Cada build verifica las reglas de dependencia (ArchUnit), el contrato OpenAPI, la seguridad de
los puntos de acceso (401/403) y una cobertura mínima de 70 % en la capa de servicios (JaCoCo).

## Despliegue (planes gratuitos)

1. **Supabase:** crear el proyecto, habilitar PostGIS (Database > Extensions) y ejecutar
   `infra/db/init.sql` en el editor SQL **cambiando las contraseñas de los roles**. Crear el bucket
   privado `fotos-incidentes` en Storage.
2. **Claves:** generar el par RSA (comandos en `.env.example`) y un `SECRETO_SERVICIOS` aleatorio.
3. **Render:** New > Blueprint con `render.yaml`; completar las variables de cada servicio.
   Copiar el deploy hook de cada servicio a los secretos de GitHub
   (`RENDER_DEPLOY_HOOK_GATEWAY`, `RENDER_DEPLOY_HOOK_MS_USUARIOS`, `..._MS_RUTAS`,
   `..._MS_INCIDENTES`, `..._MS_ALERTAS`).
4. **Vercel:** importar el repositorio con `frontend` como directorio raíz y definir
   `VITE_API_URL` con la URL del gateway.
5. **Calentamiento:** definir en GitHub las variables `URL_GATEWAY`, `URL_MS_USUARIOS`,
   `URL_MS_RUTAS`, `URL_MS_INCIDENTES` y `URL_MS_ALERTAS`, y ejecutar el flujo
   «calentamiento» unos minutos antes de cada demostración.

Al fusionar en `main`, GitHub Actions prueba y despliega solo el servicio que cambió.
