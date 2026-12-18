# Cronograma del proyecto: backend de Clínica PetSalud

Registro de las actividades del desarrollo, desde la integración de la seguridad (semana 3) hasta la Evaluación Final Transversal (semana 9).

**Jefe de proyecto.** El trabajo es individual, con autorización del docente: **María Ibaceta Jofre** es la jefa de proyecto en todos los pasos.

**Origen de las fechas.**
- La fecha de término es la del commit o la etiqueta que respalda el paso (`git log`).
- La fecha de inicio sale del registro de trabajo de cada semana, que no se versiona. Donde no hay un registro que la respalde, la celda dice "sin registro": ninguna fecha se estima.

## Semana 3: seguridad del backend

| Paso | Actividad | Jefe de proyecto | Inicio | Término | Entregable o evidencia | Respaldo |
|---|---|---|---|---|---|---|
| 1 | Análisis del caso y de los requisitos de seguridad | María Ibaceta Jofre | 06-11-2026 | 06-11-2026 | Plan de trabajo de la semana 3 | Registro de trabajo de la semana 3 |
| 2 | Integración de Spring Security y JWT: roles, verificación de propiedad, BCrypt, anti-XSS, bloqueo por intentos y auditoría | María Ibaceta Jofre | sin registro | 07-11-2026 | Backend con seguridad e informe de la semana 3 | [`c88ff37`](https://github.com/mariaibaceta/petsalud-backend/commit/c88ff37) · etiqueta [`s3-entrega`](https://github.com/mariaibaceta/petsalud-backend/tree/s3-entrega) |

## Semana 6: pruebas unitarias

| Paso | Actividad | Jefe de proyecto | Inicio | Término | Entregable o evidencia | Respaldo |
|---|---|---|---|---|---|---|
| 3 | Análisis de los requisitos y plan de pruebas | María Ibaceta Jofre | 26-11-2026 | 26-11-2026 | Plan de pruebas por entidad | Registro de trabajo de la semana 6 |
| 4 | Entorno de pruebas: JaCoCo, reporte HTML de Surefire y agente de Mockito | María Ibaceta Jofre | 27-11-2026 | 28-11-2026 | Reportes de cobertura y de resultados | [`1a65d08`](https://github.com/mariaibaceta/petsalud-backend/commit/1a65d08) |
| 5 | Pruebas unitarias de Cita, Expediente médico, Mascota y Venta, y corrección de los defectos D1 a D8 (ciclo rojo, verde) | María Ibaceta Jofre | 27-11-2026 | 28-11-2026 | 443 pruebas en verde y umbral de cobertura | [`21a12da`](https://github.com/mariaibaceta/petsalud-backend/commit/21a12da) · [`f540c1c`](https://github.com/mariaibaceta/petsalud-backend/commit/f540c1c) · [`18e02f3`](https://github.com/mariaibaceta/petsalud-backend/commit/18e02f3) |
| 6 | README con las pruebas, la cobertura y los cambios | María Ibaceta Jofre | 28-11-2026 | 28-11-2026 | README e informe de la semana 6 | [`35d3522`](https://github.com/mariaibaceta/petsalud-backend/commit/35d3522) · etiqueta [`s6-entrega`](https://github.com/mariaibaceta/petsalud-backend/tree/s6-entrega) |

## Semana 8: documentación con OpenAPI y HATEOAS

| Paso | Actividad | Jefe de proyecto | Inicio | Término | Entregable o evidencia | Respaldo |
|---|---|---|---|---|---|---|
| 7 | Análisis de los requisitos de documentación | María Ibaceta Jofre | 14-12-2026 | 14-12-2026 | Plan de la semana 8 | Registro de trabajo de la semana 8 |
| 8 | Configuración de springdoc-openapi y Spring HATEOAS | María Ibaceta Jofre | sin registro | 14-12-2026 | Swagger UI y formato HAL | [`04b2fe3`](https://github.com/mariaibaceta/petsalud-backend/commit/04b2fe3) |
| 9 | Documentación de los 49 endpoints y enlaces HATEOAS por rol y estado | María Ibaceta Jofre | sin registro | 14-12-2026 | Contrato `docs/openapi.json` | [`1a706c2`](https://github.com/mariaibaceta/petsalud-backend/commit/1a706c2) |
| 10 | Pruebas del contrato OpenAPI y del recorrido de enlaces | María Ibaceta Jofre | sin registro | 14-12-2026 | 614 pruebas en verde | [`2064212`](https://github.com/mariaibaceta/petsalud-backend/commit/2064212) |
| 11 | Colección de Postman y verificación en GitHub Actions | María Ibaceta Jofre | sin registro | 14-12-2026 | `postman/` y `.github/workflows/ci.yml` | [`d716feb`](https://github.com/mariaibaceta/petsalud-backend/commit/d716feb) |
| 12 | README con la documentación de la API | María Ibaceta Jofre | sin registro | 14-12-2026 | README e informe de la semana 8 | [`a0b3a04`](https://github.com/mariaibaceta/petsalud-backend/commit/a0b3a04) · etiqueta [`s8-entrega`](https://github.com/mariaibaceta/petsalud-backend/tree/s8-entrega) |

## Semana 9: Evaluación Final Transversal

| Paso | Actividad | Jefe de proyecto | Inicio | Término | Entregable o evidencia | Respaldo |
|---|---|---|---|---|---|---|
| 13 | Análisis de los requisitos de la EFT y plan por fases | María Ibaceta Jofre | 17-12-2026 | 17-12-2026 | Plan de la EFT | Registro de trabajo de la semana 9 |
| 14 | Línea base: `./mvnw clean verify` sobre la entrega de la semana 8 (614 pruebas, 0 fallas) | María Ibaceta Jofre | 18-12-2026 | 18-12-2026 | Resultado de la línea base | Etiqueta [`s8-entrega`](https://github.com/mariaibaceta/petsalud-backend/tree/s8-entrega) |
| 15 | Documentación del código: Javadoc en las 92 clases, `package-info.java` por paquete y Javadoc HTML sin errores | María Ibaceta Jofre | 18-12-2026 | 18-12-2026 | Javadoc HTML (`./mvnw javadoc:javadoc`) | [`5480494`](https://github.com/mariaibaceta/petsalud-backend/commit/5480494) |
| 16 | Cronograma del proyecto | María Ibaceta Jofre | 18-12-2026 | 18-12-2026 | Este archivo | [`2f0baf3`](https://github.com/mariaibaceta/petsalud-backend/commit/2f0baf3) |
| 17 | Evidencias de ejecución: seguridad, pruebas, cobertura, arranque contra MySQL y Newman (73 peticiones, 233 comprobaciones, 0 fallas) | María Ibaceta Jofre | 18-12-2026 | 18-12-2026 | Capturas para el informe (fuera del repositorio) | Registro de trabajo de la semana 9 |
| 18 | README de la EFT: ejecución paso a paso, verificada en un clon limpio, arquitectura y Javadoc | María Ibaceta Jofre | 18-12-2026 | 18-12-2026 | `README.md` | [`a97e2d1`](https://github.com/mariaibaceta/petsalud-backend/commit/a97e2d1) |
