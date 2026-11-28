# Clínica PetSalud: backend seguro (Spring Security + JWT) y validado con pruebas unitarias

Este repositorio contiene el backend REST de **Clínica PetSalud**, una veterinaria con 4 sucursales. Gestiona usuarios, mascotas, citas, expedientes médicos, productos, ventas, recompensas y notificaciones.

Sobre el backend base entregado se integró una capa de seguridad completa:
- autenticación **JWT stateless**;
- autorización por roles **CLIENTE / VETERINARIO / ADMIN** con control de propiedad de los recursos;
- protección frente a **SQL Injection, XSS y CSRF**;
- bloqueo ante fuerza bruta;
- monitoreo de actividad sospechosa.

En la semana 6 se agregó una batería de **pruebas unitarias con JUnit y Mockito** para Cita, Expediente médico, Mascota y Venta, con reportes HTML/XML y medición de cobertura con JaCoCo. Esas pruebas detectaron defectos reales del backend, que se corrigieron siguiendo el ciclo rojo → verde (ver [Cambios de la semana 6](#cambios-de-la-semana-6)).

> Proyecto académico: Desarrollo Backend II (PBY2202), sumativas de las semanas 3 y 6, forma B.

## Contenido

- [Stack](#stack)
- [Requisitos](#requisitos)
- [Configuración (variables de entorno)](#configuración-variables-de-entorno)
- [Ejecución](#ejecución)
- [Pruebas](#pruebas)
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
| Build | Maven Wrapper (Maven 3.9.9) |
| Pruebas | JUnit Jupiter 6.0.3, Mockito 5.23.0, AssertJ 3.27.7 (vía `spring-boot-starter-test`), `@DataJpaTest` (`spring-boot-starter-data-jpa-test`) |
| Reportes y cobertura | Maven Surefire 3.5.6 (XML), Surefire Report Plugin 3.6.1 (HTML), JaCoCo 0.8.16 |

**Sobre la versión de Spring Boot.** El proyecto base usaba Spring Boot 3.3.6, cuya línea 3.3.x dejó de tener soporte OSS el 30-06-2025 y, por lo tanto, ya no recibe parches de seguridad. Se actualizó a 4.1.2, la versión vigente según el calendario oficial de Spring (soporte OSS hasta el 31-07-2027). En Boot 4 el starter `spring-boot-starter-web` quedó reemplazado por `spring-boot-starter-webmvc`, que cumple el mismo propósito (Spring MVC + Tomcat embebido). Por eso el `pom.xml` usa `spring-boot-starter-webmvc` en lugar del `spring-boot-starter-web` que nombra el enunciado.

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
| `DEMO_PASSWORD` | Contraseña de los usuarios demo (solo dev). Si se deja vacía, se genera una aleatoria y se muestra en consola | `PetSalud#2026` |

## Ejecución

```bash
./mvnw spring-boot:run          # http://localhost:8080
```

## Pruebas

Ninguna prueba necesita MySQL: las unitarias no usan base de datos y las de integración usan H2 en memoria.

### Tipos de prueba

| Tipo | Dónde | Qué valida | Cantidad |
|---|---|---|---|
| **Unitarias** (JUnit + Mockito, sin Spring) | `src/test/java/.../unitarias/{cita,expediente,mascota,venta}` | Reglas de negocio de los servicios de Cita, Expediente médico, Mascota y Venta con repositorios simulados (`@Mock`), validación de los datos de entrada (Jakarta Validation) y acceso a los expedientes por rol (VETERINARIO y ADMIN ven cualquiera; CLIENTE solo los de sus mascotas), evaluando las reglas `@PreAuthorize` reales del controlador sin base de datos | 75 |
| Unitarias de seguridad | `src/test/java/.../security` | Bloqueo por intentos fallidos (reloj controlado) y validador anti-XSS | 22 |
| Persistencia (`@DataJpaTest`, H2) | `src/test/java/.../persistencia` | Que eliminar una mascota no borre su historial clínico (mapeo JPA) | 3 |
| Integración y seguridad (`@SpringBootTest` + MockMvc + H2) | `src/test/java/.../seguridad` | Matriz de autorización (cada endpoint × cada rol, y sin token), JWT, amenazas comunes, monitoreo y largo de campos | 342 |
| Arranque del contexto | `BackendpetsaludApplicationTests` | Que la aplicación levanta con el perfil `test` | 1 |
| **Total** | | | **443** |

### Cómo ejecutarlas

```bash
./mvnw test                                   # toda la suite + reportes (JaCoCo y HTML de Surefire)
./mvnw test -Dtest='**/unitarias/**/*Test'    # solo las pruebas unitarias de las 4 entidades
./mvnw verify                                 # suite + umbral mínimo de cobertura (jacoco:check)
```

### Dónde ver los reportes

| Reporte | Ruta (se genera con `./mvnw test`) |
|---|---|
| Resultados en HTML | `target/reports/surefire.html` |
| Resultados en XML (uno por clase) | `target/surefire-reports/TEST-*.xml` |
| Cobertura (JaCoCo) en HTML, XML y CSV | `target/site/jacoco/index.html`, `jacoco.xml`, `jacoco.csv` |

### Resultados (28-11-2026, JDK 21)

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
- `./mvnw verify` exige como mínimo 90 % de líneas y 85 % de ramas en cada uno de esos 4 servicios. El umbral se fijó después de medir.

Las pruebas de seguridad de la semana 3 también se ejecutaron manualmente con Postman (Collection Runner) contra la aplicación levantada con MySQL.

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

Otros cambios: los roles pasan a llamarse **CLIENTE, VETERINARIO y ADMIN** (antes EMPLEADO y GERENTE) y los servicios usan inyección por constructor.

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
| `POST /api/auth/login` · `POST /api/usuarios/registro` (rol forzado a CLIENTE) | público | público | público |
| `GET /api/usuarios/{id}` | propio | ✔ | ✔ |
| `PUT /api/usuarios/{id}` | propio | propio | ✔ |
| `PUT /api/usuarios/{id}/rol` · `DELETE /api/usuarios/{id}` | ✘ | ✘ | ✔ |
| `GET /api/usuarios` | ✘ | ✔ | ✔ |
| `POST /api/mascotas/propietario/{id}` · `GET/PUT /api/mascotas/{id}` · `GET /api/mascotas/propietario/{id}` | propio | ✔ | ✔ |
| `DELETE /api/mascotas/{id}` (solo si la mascota no tiene historial clínico) | propio | ✘ | ✔ |
| `POST /api/citas` · `GET /api/citas/{id}` · `DELETE /api/citas/{id}` · `GET /api/citas/mascota/{id}` | propio | ✔ | ✔ |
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
| `DELETE /api/recompensas/{id}` | ✘ | ✘ | ✔ |
| `POST /api/notificaciones/usuario/{id}` | ✘ | ✔ | ✔ |
| `GET /api/notificaciones/{id}` · `/usuario/{id}` · `/usuario/{id}/no-leidas` | propio | ✔ | ✔ |
| `PUT /api/notificaciones/{id}/leida` · `DELETE /api/notificaciones/{id}` | propio | ✘ | ✔ |

Cada fila está verificada con pruebas automatizadas en `MatrizAutorizacionTest` (cada endpoint × 4 usuarios, más el caso sin token).

## Medidas de seguridad por amenaza

| Amenaza | Medidas |
|---|---|
| Acceso no autorizado / IDOR | JWT obligatorio; reglas por URL + `@PreAuthorize` en los 44 métodos (`denyAll` por defecto); verificación de propiedad (`@authz`); rol vigente releído desde la BD; DTOs sin datos sensibles |
| Escalada y asignación masiva | El registro no acepta `rol` ni `id` (siempre CLIENTE); solo el ADMIN asigna roles |
| Robo de credenciales / fuerza bruta | BCrypt (costo 12); política de contraseña; mensaje genérico; bloqueo por email/IP con 429 |
| Manipulación de token | HS256 con secreto ≥ 256 bits en variable de entorno; validación de firma, `iss` y `exp`; expiración de 60 minutos |
| SQL Injection | Solo consultas derivadas de Spring Data (parametrizadas); ids tipados; validación de tamaño y formato |
| XSS | `@TextoSeguro` (OWASP HTML Sanitizer) rechaza HTML/JS con 400; respuestas JSON; CSP `default-src 'none'`, `nosniff`, `X-Frame-Options: DENY` |
| CSRF | API stateless, sin sesión ni cookies de autenticación; JWT en la cabecera `Authorization`; CORS restringido |
| Fuga de información | Manejador global de errores sin trazas; `server.error.include-stacktrace=never`; `show-sql=false` |
| Falta de monitoreo | `logs/seguridad.log`: logins, bloqueos, tokens inválidos, 401/403 y cambios de rol, con email enmascarado y sin contraseñas ni tokens |
| Componentes sin soporte | Spring Boot 4.1.2 (soporte OSS vigente) |

## Estructura del proyecto

```
src/main/java/com/petsalud/backendpetsalud/
├── config/        DatosInicialesConfig (usuarios demo, perfiles dev/test)
├── controller/    AuthController + 8 controladores REST (DTOs y @PreAuthorize)
├── dto/           Records de entrada (validados) y salida (sin datos sensibles)
├── entity/        Entidades JPA y enum Rol (CLIENTE, VETERINARIO, ADMIN)
├── exception/     GlobalExceptionHandler, ErrorRespuesta y excepciones de dominio
├── repository/    Repositorios Spring Data (consultas derivadas parametrizadas)
├── security/      SecurityConfig, JwtUtil, JwtAuthenticationFilter, handlers 401/403,
│                  UsuarioDetails(Service), AutorizacionService (@authz), IntentosLoginService,
│                  AuditoriaSeguridad, Permisos
├── service/       Interfaces e implementaciones de negocio
└── validation/    @TextoSeguro (anti-XSS)
src/main/resources/  application.properties (sin secretos), logback-spring.xml
src/test/java/com/petsalud/backendpetsalud/
├── unitarias/     Pruebas unitarias (JUnit + Mockito) por entidad:
│                  cita/, expediente/, mascota/, venta/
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
