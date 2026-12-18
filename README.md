# Clínica PetSalud: backend seguro, probado y documentado con OpenAPI y HATEOAS

Este repositorio contiene el backend REST de **Clínica PetSalud**, una veterinaria con 4 sucursales. Gestiona usuarios, mascotas, citas, expedientes médicos, productos, ventas, recompensas y notificaciones.

Sobre el backend base entregado se integró una capa de seguridad completa:
- autenticación **JWT stateless**;
- autorización por roles **CLIENTE / VETERINARIO / ADMIN** con control de propiedad de los recursos;
- protección frente a **SQL Injection, XSS y CSRF**;
- bloqueo ante fuerza bruta;
- monitoreo de actividad sospechosa.

En la semana 6 se agregó una batería de **pruebas unitarias con JUnit y Mockito** para Cita, Expediente médico, Mascota y Venta, con reportes HTML/XML y medición de cobertura con JaCoCo. Esas pruebas detectaron defectos reales del backend, que se corrigieron siguiendo el ciclo rojo → verde (ver [Cambios de la semana 6](#cambios-de-la-semana-6)).

En la semana 8 se documentaron los 49 endpoints con **OpenAPI** (Swagger UI) y las respuestas pasaron a incluir enlaces **HATEOAS** en formato HAL, según el rol y el estado de cada recurso (ver [Documentación de la API](#documentación-de-la-api) y [HATEOAS](#hateoas)).

En la semana 9 (Evaluación Final Transversal) se documentó el código fuente con **Javadoc** en todas las clases y paquetes, se agregó la [ejecución paso a paso](#ejecución-paso-a-paso) y se registró el [cronograma del proyecto](docs/CRONOGRAMA.md). El comportamiento y el contrato de la API no cambiaron (ver [Cambios de la EFT](#cambios-de-la-eft-semana-9)).

> Proyecto académico: Desarrollo Backend II (PBY2202), sumativas de las semanas 3, 6 y 8 y Evaluación Final Transversal (semana 9), forma B.

## Contenido

- [Stack](#stack)
- [Arquitectura](#arquitectura)
- [Requisitos](#requisitos)
- [Configuración (variables de entorno)](#configuración-variables-de-entorno)
- [Ejecución paso a paso](#ejecución-paso-a-paso)
- [Documentación de la API](#documentación-de-la-api)
- [Documentación del código (Javadoc)](#documentación-del-código-javadoc)
- [HATEOAS](#hateoas)
- [Postman y Newman](#postman-y-newman)
- [Pruebas](#pruebas)
- [Cronograma](#cronograma)
- [Cambios de la EFT (semana 9)](#cambios-de-la-eft-semana-9)
- [Cambios de la semana 8](#cambios-de-la-semana-8)
- [Cambios de la semana 6](#cambios-de-la-semana-6)
- [Usuarios de prueba](#usuarios-de-prueba-solo-desarrollo)
- [Flujo de autenticación JWT](#flujo-de-autenticación-jwt)
- [Matriz de roles y endpoints](#matriz-de-roles-y-endpoints)
- [Medidas de seguridad por amenaza](#medidas-de-seguridad-por-amenaza)
- [Estructura del proyecto](#estructura-del-proyecto)
- [Autor](#autor)

## Stack

| Componente | Versión |
|---|---|
| Java | 17 o superior (probado con 21) |
| Spring Boot | **4.1.2** (actualizado desde 3.3.6, que no tiene soporte OSS) |
| Spring Security | 7.1.2 |
| jjwt (io.jsonwebtoken) | 0.13.0 |
| Hibernate ORM | 7.4 |
| Base de datos | MySQL 8.x (ejecución) · H2 en memoria (pruebas) |
| Validación / XSS | Jakarta Bean Validation + OWASP Java HTML Sanitizer 20261103.2 |
| Documentación | springdoc-openapi 3.2.0 (compilado contra Spring Boot 4.1.2), OpenAPI 3.1 y Swagger UI |
| Hipermedia | Spring HATEOAS 3.1.3 (`spring-boot-starter-hateoas`), formato HAL |
| Build | Maven Wrapper (Maven 3.9.9) |
| Pruebas | JUnit Jupiter 6.0.3, Mockito 5.23.0, AssertJ 3.27.7 (vía `spring-boot-starter-test`), `@DataJpaTest` (`spring-boot-starter-data-jpa-test`) |
| Reportes y cobertura | Maven Surefire 3.5.6 (XML), Surefire Report Plugin 3.6.1 (HTML), JaCoCo 0.8.16 |

**Sobre la versión de Spring Boot.** El proyecto base usaba Spring Boot 3.3.6, cuya línea 3.3.x dejó de tener soporte OSS el 30-06-2025 y, por lo tanto, ya no recibe parches de seguridad. Se actualizó a 4.1.2, la versión vigente según el calendario oficial de Spring (soporte OSS hasta el 31-07-2027). En Boot 4 el starter `spring-boot-starter-web` quedó reemplazado por `spring-boot-starter-webmvc`, que cumple el mismo propósito (Spring MVC + Tomcat embebido). Por eso el `pom.xml` usa `spring-boot-starter-webmvc` en lugar del `spring-boot-starter-web` que nombra el enunciado.

## Arquitectura

El backend es una sola aplicación Spring Boot organizada por **dominios**. Cada dominio tiene su controlador, su servicio (interfaz e implementación), su repositorio y su ensamblador HATEOAS, y se documenta en un grupo propio de OpenAPI. Esos grupos corresponden a **microservicios lógicos**: comparten el despliegue y la base de datos, pero su contrato se lee y se prueba por separado.

| Grupo de documentación (microservicio lógico) | Rutas | Endpoints |
|---|---|---|
| `usuarios` | `/api` (punto de entrada), `/api/auth/**`, `/api/usuarios/**` | 8 |
| `mascotas` | `/api/mascotas/**` | 5 |
| `citas` | `/api/citas/**` | 8 |
| `expedientes` | `/api/expedientes/**` | 5 |
| `catalogo-y-ventas` | `/api/productos/**`, `/api/ventas/**` | 11 |
| `recompensas-y-notificaciones` | `/api/recompensas/**`, `/api/notificaciones/**` | 12 |
| `completo` | `/api/**` | 49 |

Capas transversales: seguridad (`security/`: JWT, roles, `@authz`, bloqueo por intentos y auditoría), manejo de errores (`exception/`), validación (`validation/`) y documentación (`config/`). `GET /api` integra los dominios: devuelve los enlaces que el rol autenticado puede seguir.

## Requisitos

- JDK 17 o superior.
- MySQL 8.x. Para levantarlo con Docker:

  ```bash
  docker run -d --name petsalud-mysql -p 3306:3306 \
    -e MYSQL_ROOT_PASSWORD=<root> -e MYSQL_DATABASE=petsalud_db \
    -e MYSQL_USER=petsalud_app -e MYSQL_PASSWORD=<clave> mysql:8.4
  ```

- Para las pruebas **no se necesita MySQL**.

## Configuración (variables de entorno)

En el código no hay ningún secreto. Copie `.env.example` como `.env` (archivo excluido de git) y complete los valores. Spring Boot lo carga automáticamente. También puede definirlos como variables de entorno del sistema.

| Variable | Descripción | Ejemplo |
|---|---|---|
| `DB_URL` | URL JDBC | `jdbc:mysql://localhost:3306/petsalud_db?sslMode=PREFERRED&serverTimezone=UTC` |
| `DB_USERNAME` / `DB_PASSWORD` | Credenciales de MySQL | `petsalud_app` / `***` |
| `JWT_SECRET` | **Base64 de al menos 32 bytes (256 bits)**. Si falta o es corto, la app no arranca | `openssl rand -base64 48` |
| `JWT_EXPIRATION_MINUTES` | Vigencia del token | `60` |
| `JWT_ISSUER` | Emisor (claim `iss`) | `petsalud-backend` |
| `CORS_ALLOWED_ORIGINS` | Orígenes permitidos, separados por coma | `http://localhost:4200` |
| `SPRING_PROFILES_ACTIVE` | `dev` (carga los datos de demostración) o `prod` | `dev` |
| `API_DOCS_ENABLED` | Publica Swagger UI y `/v3/api-docs`. Se recomienda `false` en producción | `true` |
| `DEMO_PASSWORD` | Contraseña de los usuarios demo (solo dev). Si se deja vacía, se genera una aleatoria y se muestra en consola | `PetSalud#2026` |

## Ejecución paso a paso

Los comandos están escritos para Linux o macOS; en Windows use `mvnw.cmd` en lugar de `./mvnw`.

1. **Clonar el repositorio.**

   ```bash
   git clone https://github.com/mariaibaceta/petsalud-backend.git
   cd petsalud-backend
   ```

2. **Configurar las variables de entorno.** Copie la plantilla y complete los valores (ver la tabla de la sección anterior). Para `JWT_SECRET` genere un valor nuevo:

   ```bash
   cp .env.example .env
   openssl rand -base64 48        # pegue el resultado en JWT_SECRET
   ```

3. **Levantar MySQL** con el comando de la sección [Requisitos](#requisitos), usando en `.env` el mismo usuario, contraseña y puerto. Compruebe que el contenedor está en marcha:

   ```bash
   docker ps --filter name=petsalud-mysql
   ```

4. **Arrancar la aplicación.** Al terminar, la consola muestra `Started BackendpetsaludApplication`. Hibernate crea o actualiza las tablas (`DDL_AUTO`, por defecto `update`) y el perfil `dev`, activo por defecto, carga los [usuarios de prueba](#usuarios-de-prueba-solo-desarrollo).

   ```bash
   ./mvnw spring-boot:run          # http://localhost:8080
   ```

5. **Abrir Swagger UI** en `http://localhost:8080/swagger-ui.html`.

6. **Obtener un token** y usarlo:

   ```bash
   curl -s -X POST http://localhost:8080/api/auth/login \
     -H "Content-Type: application/json" \
     -d '{"email":"ana@cliente.cl","password":"<DEMO_PASSWORD>"}'

   curl -s http://localhost:8080/api -H "Authorization: Bearer <token>"
   ```

7. **Ejecutar las pruebas** (no necesitan MySQL ni la aplicación en marcha):

   ```bash
   ./mvnw clean verify
   ```

## Documentación de la API

| Recurso | Dirección |
|---|---|
| Swagger UI | `http://localhost:8080/swagger-ui.html` |
| Contrato OpenAPI 3.1 (JSON) | `http://localhost:8080/v3/api-docs` |
| Contrato versionado | [`docs/openapi.json`](docs/openapi.json) |

**Autorizarse en Swagger UI:** ejecute `POST /api/auth/login` con un usuario de prueba, copie el `token` de la respuesta, pulse **Authorize** y péguelo (sin la palabra `Bearer`).

**Grupos.** El selector de Swagger UI separa la documentación por dominio: `completo`, `usuarios`, `mascotas`, `citas`, `expedientes`, `catalogo-y-ventas` y `recompensas-y-notificaciones`. El backend se despliega como una sola aplicación; los grupos corresponden a microservicios lógicos.

**Seguridad.** Swagger UI y `/v3/api-docs` tienen su propia cadena de filtros (`DocumentacionSecurityConfig`): solo GET, sin token y con una CSP que permite recursos del mismo origen. Las reglas y la CSP de `/api/**` no cambian.

**Mantener el contrato al día.** Una prueba compara `/v3/api-docs` con `docs/openapi.json` y falla si la API cambia sin actualizar el archivo. Después de un cambio intencional se regenera así:

```bash
./mvnw test -Dtest=ContratoOpenApiTest -Dopenapi.actualizar=true
```

## Documentación del código (Javadoc)

Todas las clases, interfaces, records y enums de `src/main/java` tienen Javadoc con su responsabilidad, y cada paquete tiene su `package-info.java`. Los métodos públicos de controladores, servicios, ensambladores, seguridad, configuración, validadores y manejo de errores explican sus parámetros, su resultado y las excepciones de negocio. Las pruebas describen en su Javadoc de clase qué validan y de qué tipo son.

Para generar la documentación HTML:

```bash
./mvnw javadoc:javadoc          # abre target/reports/apidocs/index.html
```

La generación revisa la sintaxis, el HTML y las referencias de los comentarios (`doclint`) y termina sin errores ni advertencias.

## HATEOAS

Las respuestas usan HAL (`application/hal+json`): `_links` contiene los enlaces y `_embedded` los elementos de una colección. Una colección vacía no trae `_embedded`. `GET /api` es el punto de entrada: desde ahí se llega al resto siguiendo enlaces.

```json
{
  "id": 1,
  "estado": "Agendada",
  "mascotaId": 1,
  "_links": {
    "self": { "href": "http://localhost:8080/api/citas/1" },
    "mascota": { "href": "http://localhost:8080/api/mascotas/1" },
    "expedientes-mascota": { "href": "http://localhost:8080/api/expedientes/mascota/1" },
    "cancelar": { "href": "http://localhost:8080/api/citas/1", "title": "DELETE: cancelar la cita" }
  }
}
```

- **Enlaces condicionados:** un enlace solo aparece si quien consulta puede usarlo. Por ejemplo, `completar` se ofrece al personal y desaparece cuando la cita deja de estar Agendada. Esto no reemplaza la seguridad, que sigue en `SecurityConfig` y `@PreAuthorize`.
- **Enlaces de acción:** su `title` empieza con el método HTTP (`POST`, `PUT` o `DELETE`). Los que no tienen `title` se siguen con GET.
- **Paginación:** `GET /api/citas`, `/api/expedientes` y `/api/ventas` aceptan `page`, `size` (máximo 100) y `sort`, y devuelven `first`, `prev`, `next` y `last`. Solo se puede ordenar por los campos que indica cada endpoint.
- **Creaciones:** todo 201 lleva la cabecera `Location`, igual al enlace `self`.
- **Sin enlaces:** las respuestas 204 (no tienen cuerpo) y los errores (`ErrorRespuesta`).

### Glosario de relaciones

Nombres en español, minúsculas y kebab-case; el mismo nombre significa lo mismo en todos los recursos. `self`, `first`, `prev`, `next` y `last` son los estándar de IANA.

| Relación | Destino |
|---|---|
| `api` | Punto de entrada |
| `usuarios`, `citas`, `expedientes`, `productos`, `ventas` | Colección completa |
| `usuario`, `propietario`, `cliente`, `veterinario` | Usuario relacionado, según su papel |
| `mascota`, `producto` | Recurso relacionado |
| `mascotas-propietario` | Mascotas de un usuario |
| `citas-mascota`, `expedientes-mascota` | Historial de una mascota |
| `ventas-cliente`, `recompensas-usuario`, `saldo`, `notificaciones-usuario`, `no-leidas` | Datos de un usuario |
| `categoria`, `stock-bajo` | Listados de productos filtrados |
| `crear`, `actualizar`, `eliminar` | Acciones generales |
| `login`, `agendar-cita`, `completar`, `cancelar`, `canjear`, `marcar-leida`, `cambiar-rol` | Acciones del dominio |

## Postman y Newman

La carpeta [`postman/`](postman) trae una colección de 73 peticiones que recorre los 49 endpoints, sigue enlaces y comprueba códigos, `_links` y `Location`.

1. En Postman, **Import** → los dos archivos de `postman/`. También se puede importar `docs/openapi.json` para generar una colección desde el contrato.
2. En el entorno `petsalud-local`, escriba en `demoPassword` la contraseña de los usuarios de prueba. El archivo no la incluye.
3. Ejecute la colección completa con **Run**: los primeros pasos obtienen los tokens.

Desde la consola, con la aplicación en marcha:

```bash
npx newman run postman/petsalud.postman_collection.json \
  -e postman/petsalud-local.postman_environment.json --env-var demoPassword='<contraseña>'
```

## Pruebas

Ninguna prueba necesita MySQL: las unitarias no usan base de datos y las de integración usan H2 en memoria.

### Tipos de prueba

| Tipo | Dónde (`src/test/java/.../`) | Qué valida |
|---|---|---|
| **Unitarias** (JUnit + Mockito, sin Spring) | `unitarias/{cita,expediente,mascota,venta,recompensa}` | Reglas de negocio de los servicios con repositorios simulados, validación de los datos de entrada y acceso a los expedientes por rol |
| Unitarias de seguridad | `security` | Bloqueo por intentos fallidos y validador anti-XSS |
| Documentación, por reflexión | `documentacion/DocumentacionCompletaTest` | Que cada endpoint tenga `@Operation`, `@ApiResponses` y parámetros descritos |
| Persistencia (`@DataJpaTest`, H2) | `persistencia` | Que eliminar una mascota no borre su historial clínico |
| Integración y seguridad (MockMvc + H2) | `seguridad` | Matriz de autorización (cada endpoint × cada rol, y sin token), JWT, amenazas comunes, monitoreo y largo de campos |
| Integración de la semana 8 | `integracion` | Endpoints nuevos: listados paginados, canje, saldo, detalle de venta y observaciones |
| Contrato y Swagger UI | `documentacion` | Que el documento OpenAPI coincida con las rutas reales, con las respuestas y con `docs/openapi.json` |
| HATEOAS | `hateoas` | Enlaces por rol y estado, `Location` y un recorrido automático desde `GET /api` que sigue todos los enlaces |
| Arranque del contexto | `BackendpetsaludApplicationTests` | Que la aplicación levanta con el perfil `test` |

### Cómo ejecutarlas

```bash
./mvnw test                                   # toda la suite + reportes (JaCoCo y HTML de Surefire)
./mvnw test -Dtest='**/unitarias/**/*Test'    # solo las pruebas unitarias por entidad
./mvnw verify                                 # suite + umbral mínimo de cobertura (jacoco:check)
```

### Dónde ver los reportes

| Reporte | Ruta (se genera con `./mvnw test`) |
|---|---|
| Resultados en HTML | `target/reports/surefire.html` |
| Resultados en XML (uno por clase) | `target/surefire-reports/TEST-*.xml` |
| Cobertura (JaCoCo) en HTML, XML y CSV | `target/site/jacoco/index.html`, `jacoco.xml`, `jacoco.csv` |

### Resultados de la EFT (18-12-2026, JDK 21)

- `./mvnw clean verify`: **614 pruebas, 0 fallas, 0 errores, 0 omitidas**, sin advertencias y con el umbral de cobertura cumplido.
- Cobertura global: 98,0 % de líneas (1248/1273) y 78,6 % de ramas (286/364).
- Aplicación contra MySQL 8.4 y colección de Postman con Newman: 73 peticiones y 233 comprobaciones, 0 fallas.
- `./mvnw javadoc:javadoc`: 0 errores y 0 advertencias.
- `docs/openapi.json` sin cambios respecto de la semana 8: la prueba de contrato sigue en verde.

### Resultados de la semana 8 (14-12-2026, JDK 21)

- `./mvnw clean verify`: **614 pruebas, 0 fallas, 0 errores, 0 omitidas**, sin advertencias y con el umbral de cobertura cumplido.
- Cobertura global: 98,0 % de líneas y 78,6 % de ramas. `RecompensaServiceImpl` (100 % de líneas y ramas) se sumó al umbral mínimo, que ahora cubre 5 servicios.
- Recorrido de enlaces desde `GET /api`, sin enlaces rotos: ADMIN, 62 enlaces GET y 59 acciones; VETERINARIO, 60 y 36; los dos clientes de prueba, 24 y 12, y 26 y 13.
- Colección de Postman, con el Runner y con Newman: 73 peticiones y 233 comprobaciones, 0 fallas.
- Lint del contrato (`npx @redocly/cli lint docs/openapi.json`): válido, 0 errores y 4 advertencias aceptadas (falta de licencia, servidor `localhost` y dos rutas que Spring resuelve sin ambigüedad).

### Resultados de la semana 6 (28-11-2026, JDK 21)

- `./mvnw clean verify`: **443 pruebas, 0 fallas, 0 errores, 0 omitidas**, sin advertencias y con el umbral de cobertura cumplido (53,3 s).
- Solo las unitarias de las 4 entidades (`-Dtest='**/unitarias/**/*Test'`): 75 pruebas, 0 fallas.
- Cobertura de los servicios de las 4 entidades evaluadas:

| Servicio | Líneas (suite completa) | Ramas (suite completa) | Líneas (solo unitarias) | Ramas (solo unitarias) |
|---|---|---|---|---|
| `CitaServiceImpl` | 100 % (43/43) | 90 % (18/20) | 90,7 % (39/43) | 90 % (18/20) |
| `ExpedienteMedicoServiceImpl` | 100 % (31/31) | 100 % (12/12) | 93,5 % (29/31) | 100 % (12/12) |
| `MascotaServiceImpl` | 100 % (26/26) | 100 % (6/6) | 92,3 % (24/26) | 100 % (6/6) |
| `VentaServiceImpl` | 100 % (39/39) | 100 % (12/12) | 92,3 % (36/39) | 100 % (12/12) |

- Cobertura global del proyecto (suite completa): 96,6 % de líneas, 72,6 % de ramas y 94,7 % de instrucciones.
- Las líneas que las pruebas unitarias no cubren son métodos que solo delegan en el repositorio (`findById`, `findAll` y similares); esos métodos sí quedan cubiertos por las pruebas de integración.
- `./mvnw verify` exige como mínimo 90 % de líneas y 85 % de ramas en cada uno de esos servicios. El umbral se fijó después de medir.

Las pruebas de seguridad de la semana 3 también se ejecutaron manualmente con Postman (Collection Runner) contra la aplicación levantada con MySQL.

## Cronograma

El registro de las actividades de cada semana, con su jefe de proyecto, sus fechas y el commit o la etiqueta que las respalda, está en [`docs/CRONOGRAMA.md`](docs/CRONOGRAMA.md). Las entregas anteriores quedan marcadas con las etiquetas `s3-entrega`, `s6-entrega` y `s8-entrega`.

## Cambios de la EFT (semana 9)

| Cambio | Detalle |
|---|---|
| Javadoc en todo el código | Las 92 clases de `src/main/java` y los 11 paquetes (`package-info.java`) documentados; los comentarios explican la responsabilidad y el porqué de las reglas de negocio |
| Javadoc HTML | `maven-javadoc-plugin` configurado: `./mvnw javadoc:javadoc` sin errores ni advertencias |
| Comentarios corregidos | Los valores permitidos de `Cita.estado` y `Notificacion.tipo` (este último omitía "Adopción") y el comentario del umbral de cobertura del `pom.xml` (5 servicios) |
| Documentación del repositorio | Ejecución paso a paso, arquitectura por dominios y [cronograma](docs/CRONOGRAMA.md) |
| `.gitignore` | Excluye las exportaciones del código (`codigo_*.xml`) |

Sin cambios de comportamiento: las mismas 614 pruebas en verde y el mismo contrato OpenAPI.

## Cambios de la semana 8

| Cambio | Detalle |
|---|---|
| Documentación OpenAPI | Los 49 endpoints, con ejemplos y todos sus códigos de respuesta |
| Respuestas con hipermedia | Todas las respuestas con cuerpo llevan `_links`. Los listados dejan de ser un arreglo JSON: los elementos van en `_embedded` |
| `GET /api` | Punto de entrada con los enlaces del rol autenticado |
| `GET /api/citas` y `GET /api/expedientes` | Listados globales paginados, solo para el personal. `GET /api/ventas` también se pagina |
| `POST /api/citas` | Recibe los datos en el cuerpo JSON (antes, como parámetros de la URL) |
| Canje de puntos | `POST /api/recompensas/usuario/{id}/canjes` y `GET /api/recompensas/usuario/{id}/saldo`. Un canje mayor que el saldo responde 400 |
| Detalle de venta | Cada línea guarda cantidad, precio unitario al momento de la compra y subtotal |
| Expedientes | Nuevo campo opcional `observaciones` |
| Cancelar cita y marcar notificación como leída | Devuelven 200 con el recurso actualizado (antes, 204) |
| 404 uniforme | Los `GET /{id}` de un recurso inexistente devuelven `ErrorRespuesta` (antes, sin cuerpo) |
| Inyección por constructor | También en Notificación, Producto y Recompensa |

**Bases de datos existentes:** el detalle de venta usa la tabla nueva `detalle_ventas`. Las ventas anteriores, guardadas en `venta_productos`, no se migran: conservan su total, pero aparecen sin detalle.

## Cambios de la semana 6

Las pruebas unitarias se escribieron primero, se ejecutaron en rojo y recién entonces se corrigió el código (ciclo rojo → verde). Defectos encontrados y corregidos:

| # | Defecto detectado por las pruebas | Corrección |
|---|---|---|
| D1 | No se controlaban los horarios del veterinario: se podían agendar dos citas superpuestas | Cada cita dura 30 minutos (`citas.duracion-minutos`). No se agenda si el veterinario tiene otra cita no cancelada que se superpone; un horario contiguo sí se permite |
| D2 | Se aceptaba cualquier cambio de estado (incluso Cancelada → Completada) | Estados **Agendada, Completada y Cancelada**: solo una cita Agendada pasa a Completada o Cancelada; las otras dos son finales |
| D3 | Cancelar una cita la borraba | `DELETE /api/citas/{id}` cambia el estado a Cancelada y conserva la cita en el historial |
| D4 | El veterinario de un expediente llegaba como parámetro, sin control | El veterinario autenticado registra a su propio nombre (`veterinarioId` es opcional para él); el ADMIN debe indicar un usuario con rol VETERINARIO |
| D5 | Eliminar una mascota borraba en cascada sus citas y expedientes | Se quitó la cascada; una mascota con historial clínico no se puede eliminar (400) |
| D6 | Una venta rechazada por falta de stock podía dejar descontado el stock de otro producto (en memoria) | Primero se valida el stock de todas las líneas y después se descuenta |
| D7 | Prueba inestable: el bloqueo por fuerza bruta de un usuario compartido rompía otras pruebas según el orden de ejecución | La prueba usa un usuario exclusivo; el bloque de pruebas "Fuerza bruta" se ejecuta primero a propósito para comprobarlo |
| D8 | El sexo de la mascota aceptaba un texto vacío (`""`) | Solo se acepta `M`, `H` o el campo omitido |

Otros cambios: los roles pasan a llamarse **CLIENTE, VETERINARIO y ADMIN** (antes EMPLEADO y GERENTE) y los servicios de Cita, Expediente médico, Mascota y Venta usan inyección por constructor.

## Usuarios de prueba (solo desarrollo)

En el perfil `dev`, la aplicación crea estos usuarios, con la contraseña de `DEMO_PASSWORD` almacenada con BCrypt:

| Email | Rol | Datos asociados |
|---|---|---|
| `admin@petsalud.cl` | ADMIN | — |
| `veterinario@petsalud.cl` | VETERINARIO | Atiende citas y expedientes |
| `ana@cliente.cl` | CLIENTE | Mascotas "Luna" (id 1, con cita y expediente) y "Kira" (id 3, sin historial) |
| `bruno@cliente.cl` | CLIENTE | Mascotas "Michi" (id 2, con cita y expediente) y "Rocky" (id 4, sin historial), una venta y una recompensa |

> No usar estas credenciales fuera de un entorno local de desarrollo.

## Flujo de autenticación JWT

```
1. POST /api/auth/login  {"email":"ana@cliente.cl","password":"..."}
   → 200 {"token":"eyJ...","tipo":"Bearer","expiraEnSegundos":3600,"usuarioId":3,"email":"...","rol":"CLIENTE"}
2. Cada solicitud protegida:  Authorization: Bearer <token>
3. JwtAuthenticationFilter valida la firma HS256, el emisor y la expiración; relee el usuario y su rol desde la BD
   → SecurityContext (sin sesión HTTP) → reglas por URL + @PreAuthorize
4. Token ausente, inválido, manipulado o expirado → 401 JSON · Rol o propiedad insuficiente → 403 JSON
```

- **Claims del token:** `sub` (email), `rol`, `iss`, `iat`, `exp` y `jti`. No incluye datos sensibles.
- **Bloqueo por intentos fallidos:** 5 por email o 20 por IP bloquean durante 15 minutos (respuesta **429** con `Retry-After`).

## Matriz de roles y endpoints

"propio" significa que el recurso debe pertenecer al usuario autenticado; si no, la respuesta es 403. Todos los endpoints, salvo login y registro, exigen un JWT válido.

| Endpoint | CLIENTE | VETERINARIO | ADMIN |
|---|---|---|---|
| `GET /api` (los enlaces dependen del rol) | ✔ | ✔ | ✔ |
| `POST /api/auth/login` · `POST /api/usuarios/registro` (rol forzado a CLIENTE) | público | público | público |
| `GET /api/usuarios/{id}` | propio | ✔ | ✔ |
| `PUT /api/usuarios/{id}` | propio | propio | ✔ |
| `PUT /api/usuarios/{id}/rol` · `DELETE /api/usuarios/{id}` | ✘ | ✘ | ✔ |
| `GET /api/usuarios` | ✘ | ✔ | ✔ |
| `POST /api/mascotas/propietario/{id}` · `GET/PUT /api/mascotas/{id}` · `GET /api/mascotas/propietario/{id}` | propio | ✔ | ✔ |
| `DELETE /api/mascotas/{id}` (solo si la mascota no tiene historial clínico) | propio | ✘ | ✔ |
| `POST /api/citas` · `GET /api/citas/{id}` · `DELETE /api/citas/{id}` · `GET /api/citas/mascota/{id}` | propio | ✔ | ✔ |
| `GET /api/citas` · `GET /api/expedientes` (paginados) | ✘ | ✔ | ✔ |
| `PUT /api/citas/{id}/estado` · `GET /api/citas/veterinario/{id}` · `GET /api/citas/entre-fechas` | ✘ | ✔ | ✔ |
| `POST /api/expedientes` | ✘ | ✔ | ✔ |
| `GET /api/expedientes/{id}` · `GET /api/expedientes/mascota/{id}` | propio | ✔ | ✔ |
| `DELETE /api/expedientes/{id}` | ✘ | ✘ | ✔ |
| `GET /api/productos` · `GET /api/productos/{id}` · `GET /api/productos/categoria` | ✔ | ✔ | ✔ |
| `POST /api/productos` · `PUT /api/productos/{id}` · `GET /api/productos/stock-bajo` | ✘ | ✔ | ✔ |
| `DELETE /api/productos/{id}` | ✘ | ✘ | ✔ |
| `POST /api/ventas` · `GET /api/ventas/{id}` · `GET /api/ventas/usuario/{id}` | propio | ✔ | ✔ |
| `GET /api/ventas` (reporte) | ✘ | ✘ | ✔ |
| `POST /api/recompensas/usuario/{id}` | ✘ | ✔ | ✔ |
| `GET /api/recompensas/{id}` · `GET /api/recompensas/usuario/{id}` | propio | ✔ | ✔ |
| `GET /api/recompensas/usuario/{id}/saldo` · `POST /api/recompensas/usuario/{id}/canjes` | propio | ✔ | ✔ |
| `DELETE /api/recompensas/{id}` | ✘ | ✘ | ✔ |
| `POST /api/notificaciones/usuario/{id}` | ✘ | ✔ | ✔ |
| `GET /api/notificaciones/{id}` · `/usuario/{id}` · `/usuario/{id}/no-leidas` | propio | ✔ | ✔ |
| `PUT /api/notificaciones/{id}/leida` · `DELETE /api/notificaciones/{id}` | propio | ✘ | ✔ |

Cada fila está verificada con pruebas automatizadas en `MatrizAutorizacionTest` (cada endpoint × 4 usuarios, más el caso sin token).

## Medidas de seguridad por amenaza

| Amenaza | Medidas |
|---|---|
| Acceso no autorizado / IDOR | JWT obligatorio; reglas por URL + `@PreAuthorize` en los 49 métodos (`denyAll` por defecto); verificación de propiedad (`@authz`); rol vigente releído desde la BD; DTOs sin datos sensibles |
| Escalada y asignación masiva | El registro no acepta `rol` ni `id` (siempre CLIENTE); solo el ADMIN asigna roles |
| Robo de credenciales / fuerza bruta | BCrypt (costo 12); política de contraseña; mensaje genérico; bloqueo por email/IP con 429 |
| Manipulación de token | HS256 con secreto ≥ 256 bits en variable de entorno; validación de firma, `iss` y `exp`; expiración de 60 minutos |
| SQL Injection | Solo consultas derivadas de Spring Data (parametrizadas); ids tipados; validación de tamaño y formato |
| XSS | `@TextoSeguro` (OWASP HTML Sanitizer) rechaza HTML/JS con 400; respuestas JSON; CSP `default-src 'none'` en la API, `nosniff`, `X-Frame-Options: DENY` |
| CSRF | API stateless, sin sesión ni cookies de autenticación; JWT en la cabecera `Authorization`; CORS restringido |
| Fuga de información | Manejador global de errores sin trazas; `server.error.include-stacktrace=never`; `show-sql=false` |
| Falta de monitoreo | `logs/seguridad.log`: logins, bloqueos, tokens inválidos, 401/403 y cambios de rol, con email enmascarado y sin contraseñas ni tokens |
| Componentes sin soporte | Spring Boot 4.1.2 (soporte OSS vigente) |

## Estructura del proyecto

```
src/main/java/com/petsalud/backendpetsalud/
├── config/        DatosInicialesConfig (usuarios demo), OpenApiConfig, EjemplosEnlaces y RespuestasApi
├── controller/    10 controladores REST (DTOs, @PreAuthorize y anotaciones OpenAPI)
├── dto/           Records de entrada (validados) y salida (sin datos sensibles)
├── entity/        Entidades JPA y enum Rol (CLIENTE, VETERINARIO, ADMIN)
├── exception/     GlobalExceptionHandler, ErrorRespuesta y excepciones de dominio
├── hateoas/       Un ensamblador por recurso (EntityModel), glosario de relaciones, SesionActual y Paginacion
├── repository/    Repositorios Spring Data (consultas derivadas parametrizadas)
├── security/      SecurityConfig, DocumentacionSecurityConfig, JwtUtil, JwtAuthenticationFilter, handlers 401/403,
│                  UsuarioDetails(Service), AutorizacionService (@authz), IntentosLoginService,
│                  AuditoriaSeguridad, Permisos
├── service/       Interfaces e implementaciones de negocio
└── validation/    @TextoSeguro (anti-XSS)
src/main/resources/  application.properties (sin secretos), logback-spring.xml
docs/openapi.json    Contrato OpenAPI versionado
docs/CRONOGRAMA.md   Cronograma del proyecto con el jefe de proyecto de cada paso
postman/             Colección y entorno (sin contraseñas)
src/test/java/com/petsalud/backendpetsalud/
├── unitarias/     Pruebas unitarias (JUnit + Mockito) por entidad:
│                  cita/, expediente/, mascota/, venta/, recompensa/
├── integracion/   EndpointsSemana8Test
├── hateoas/       EnlacesTest, RecorridoEnlacesTest
├── documentacion/ DocumentacionCompletaTest, ContratoOpenApiTest, SwaggerUiTest
├── persistencia/  MascotaHistorialJpaTest (@DataJpaTest)
├── security/      IntentosLoginServiceTest, TextoSeguroValidatorTest (unitarias)
└── seguridad/     Integración: MatrizAutorizacionTest, AutenticacionJwtTest, AmenazasComunesTest,
                   MonitoreoSeguridadTest, LongitudCamposTest
```

## Autor

Trabajo individual.

| | |
|---|---|
| **Estudiante** | María Ibaceta Jofre |
| **Carrera** | Analista Programador |
| **Asignatura** | Desarrollo Backend II (PBY2202) |
| **Profesor** | Marcelo Zepeda Aracena |
