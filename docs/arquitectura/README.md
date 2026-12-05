# Arquitectura de BiciSafe Lima

Esta carpeta acompaña al plan de gestión de arquitectura (sección 4.3 del informe), según la
ISO/IEC/IEEE 42010:2022 y el modelo C4.

| Archivo | Figura del DAS |
|---|---|
| `01-contexto.dot` | Figura 1: contexto del sistema (C4 nivel 1) |
| `02-contenedores.dot` | Figura 2: contenedores (C4 nivel 2) |
| `03-componentes-ms-incidentes.dot` | Figura 3: componentes de ms-incidentes (C4 nivel 3) |
| `../../README.md` (estructura del repositorio) | Figura 4: estructura de paquetes |
| `05-despliegue.dot` | Figura 5: despliegue |
| `06-dinamico-hu12.dot` | Figura 6: confirmación de un incidente (HU-12) |
| `adr/AD-01.md` a `adr/AD-13.md` | Tablas 9 y 10: decisiones arquitectónicas |
| `../api/*.yaml` | Tabla 13: contrato OpenAPI de cada servicio |

Regenerar las imágenes (Graphviz, gratuito):

```bash
cd docs/arquitectura
for f in *.dot; do dot -Tsvg "$f" -o "${f%.dot}.svg"; done
```

## Procedimiento de cambio (4.3.10.2)

1. Crear `adr/AD-XX.md` con estado «Propuesto» (contexto, decisión, alternativas, consecuencias).
2. Discutirlo en la Daily; si se aprueba, pasa a «Aceptado» y se actualizan el DAS, los diagramas y,
   si corresponde, el contrato en `docs/api/`.
3. Un cambio incompatible de contrato se publica como `/v2`.
4. Una decisión que queda sin efecto pasa a «Reemplazado por AD-XX»; nunca se borra.

## Verificación automática (Tabla 22)

- **Reglas de dependencia (Tabla 17):** `ArquitecturaTest` (ArchUnit) en cada servicio.
- **Contratos:** `ContratoApiTest` compara los controladores con `docs/api/<servicio>.yaml`.
- **Seguridad de los puntos de acceso:** `SeguridadEndpointsTest` (401 y 403) y `GatewayTest`.
- **Cobertura de la capa de servicios:** JaCoCo, mínimo 70 % por servicio (falla el build si no se cumple).
- **Consultas espaciales y migraciones:** `PostgisIntegracionTest` con un contenedor PostGIS en GitHub Actions.
