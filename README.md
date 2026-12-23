# API académica

API REST para registrar estudiantes y cursos, asignar cursos con control de cupos y consultar las inscripciones de un estudiante.

## Requisitos y tecnologías

- JDK 25 con `JAVA_HOME` configurado o `java` disponible en el entorno.
- Maven Wrapper incluido. La primera ejecución puede descargar Maven y sus dependencias.
- Docker Desktop con Docker Compose v2.
- Spring Boot 4.2.0, Spring Data JPA, Hibernate, PostgreSQL, Flyway, Jakarta Bean Validation y Lombok.
- JUnit, Mockito, MockMvc y Testcontainers para las pruebas. Springdoc OpenAPI 3.2.1 y Swagger UI para el contrato.

## Compilación, ejecución y pruebas

Desde la raíz del proyecto en PowerShell:

```powershell
.\mvnw.cmd clean verify
.\mvnw.cmd spring-boot:run
```

`clean verify` compila, ejecuta las pruebas y empaqueta el JAR. Para ejecutar solo las pruebas, usa `.\mvnw.cmd test`. En Linux o macOS, usa `./mvnw` con los mismos objetivos. Las pruebas de integración crean una base PostgreSQL aislada mediante Testcontainers y aplican las cinco migraciones de Flyway.

## PostgreSQL local

El Ejercicio 3 utiliza cinco migraciones Flyway: V1, V2, V3, V4 para `available_places` y V5 para `assigned_at`. Las pruebas de integración aplican las cinco migraciones sobre PostgreSQL mediante Testcontainers.

La aplicación utiliza PostgreSQL como motor activo. Docker Compose proporciona únicamente la base de datos; la aplicación Java se ejecuta desde Maven o el IDE.

1. Copia `.env.example` como `.env` y configura una contraseña local.
2. Inicia PostgreSQL:

```powershell
docker compose up -d postgres
docker compose ps
```

El servicio se publica únicamente en `127.0.0.1:15434` y usa el volumen nombrado `academic_postgres_data`. Detén el contenedor sin eliminar datos con:

```powershell
docker compose stop postgres
```

Docker Compose puede leer automáticamente `.env` para sustituir variables del archivo Compose. Spring Boot ejecutado directamente con Maven o desde el IDE no carga `.env` automáticamente. En PowerShell, carga las variables antes de iniciar la aplicación:

```powershell
Get-Content .env | Where-Object { $_ -and -not $_.StartsWith('#') } | ForEach-Object {
    $nombre, $valor = $_ -split '=', 2
    [Environment]::SetEnvironmentVariable($nombre, $valor, 'Process')
}
.\mvnw.cmd spring-boot:run
```

También pueden definirse las variables directamente en la sesión de PowerShell. `.env` es local y no debe versionarse; `.env.example` solo contiene valores de ejemplo.

Con la aplicación en ejecución:

| Recurso          | Dirección                                                                                  |
| ---------------- | ------------------------------------------------------------------------------------------ |
| Swagger UI       | [http://localhost:8090/swagger-ui/index.html](http://localhost:8090/swagger-ui/index.html) |
| Contrato OpenAPI | [http://localhost:8090/openapi.yaml](http://localhost:8090/openapi.yaml)                   |

## Endpoints

También está disponible `GET /api/courses/{code}/students?from=2026-12-01&to=2026-12-14`. Las fechas son `yyyy-MM-dd`, inclusivas para el usuario y se convierten desde la zona `America/Guatemala` a un rango de instantes con fin exclusivo. La respuesta incluye `id`, `carne`, `nombre`, `correo` y `fechaAsignacion` en ISO 8601.

| Método y ruta                     | Resultado                       | Errores de la operación                                                                                 |
| --------------------------------- | ------------------------------- | ------------------------------------------------------------------------------------------------------- |
| `POST /api/students`              | `201` con el estudiante creado  | `400` entrada inválida, `409` carné duplicado                                                           |
| `POST /api/courses`               | `201` con el curso creado       | `400` entrada inválida, `409` código duplicado                                                          |
| `POST /api/students/{id}/courses` | `201` con la inscripción creada | `400` entrada inválida, `404` estudiante o curso inexistente, `409` inscripción duplicada o curso lleno |
| `GET /api/students/{id}/courses`  | `200` con una lista de cursos   | `400` identificador inválido, `404` estudiante inexistente                                              |

Envía los cuerpos de las operaciones POST con `Content-Type: application/json`.

**Registrar estudiante**

```json
{ "carne": "202600001", "nombre": "Juan Pérez", "correo": "juan@example.com" }
```

Respuesta de ejemplo:

```json
{
  "id": 1,
  "carne": "202600001",
  "nombre": "Juan Pérez",
  "correo": "juan@example.com"
}
```

**Registrar curso**

```json
{ "codigo": "SA101", "nombre": "Software Avanzado", "capacidad": 30 }
```

Respuesta de ejemplo:

```json
{ "id": 1, "codigo": "SA101", "nombre": "Software Avanzado", "capacidad": 30 }
```

**Asignar curso a un estudiante**

Envía `{"cursoId":1}` a `POST /api/students/1/courses`. Sustituye ambos identificadores por los devueltos al registrar el estudiante y el curso. La respuesta contiene los identificadores de la inscripción, el estudiante y el curso:

```json
{ "id": 1, "estudianteId": 1, "cursoId": 1 }
```

**Consultar cursos**

`GET /api/students/1/courses` devuelve un arreglo ordenado por identificador de curso. Si el estudiante existe y no tiene cursos, devuelve `[]`.

```json
[{ "id": 1, "codigo": "SA101", "nombre": "Software Avanzado", "capacidad": 30 }]
```

Los errores usan `application/problem+json`. Los errores inesperados devuelven `500` con un mensaje genérico.

```json
{
  "type": "about:blank",
  "title": "Datos inválidos",
  "status": 400,
  "detail": "Corrija los campos indicados.",
  "instance": "/api/courses",
  "errores": [
    { "campo": "capacidad", "mensaje": "La capacidad debe ser mayor que cero." }
  ]
}
```

## Arquitectura y decisiones

La asignación conserva la capacidad original en `capacity` y el cupo actual en `available_places`. Bajo el bloqueo pesimista de la fila del curso, la transacción verifica, decrementa el cupo, genera `assigned_at` e inserta la inscripción. Si falla cualquiera de las escrituras, Spring revierte la transacción completa. El bloqueo reduce el paralelismo para asignaciones del mismo curso, pero evita sobreasignaciones y simplifica la consistencia.

Cada módulo de `com.academic_api` tiene un modelo de dominio Java puro y un paquete `infrastructure.persistence` con entidades JPA, repositorios Spring Data y mappers explícitos.

- **VSA** agrupa los archivos por operación dentro de `features`. Los módulos son `estudiante`, `curso` e `inscripcion`. El manejo uniforme de errores está en `shared.errors`.
- **REPR** define los límites HTTP. El Endpoint valida el Request, construye un Command o Query, delega al Handler y convierte el Result en Response. La consulta toma su entrada del parámetro de ruta.
- **Command/Query y Handler** separan las escrituras de la lectura. Cada caso de uso tiene un Handler con `handle()`. Los Handlers usan directamente los repositorios JPA de infraestructura para mantener el flujo sencillo.
- **Persistencia** utiliza PostgreSQL y mantiene las claves foráneas, restricciones únicas y CHECK mediante Flyway. `capacity` conserva la capacidad original y `available_places` representa el cupo actual.
- **Conflictos de registro** se detectan con una consulta previa. Si dos escrituras pasan esa comprobación, una restricción única de PostgreSQL resuelve la carrera. El Handler comprueba SQLSTATE y la restricción específica antes de traducir el error a `409`.
- **OpenAPI** se mantiene en un solo contrato YAML que Swagger UI consume directamente. Al cambiar el contrato HTTP, actualiza ese archivo y las pruebas correspondientes.

### Migraciones de Flyway

## Ejercicio 4: autenticacion y autorizacion

La API usa Spring Security como servidor de recursos OAuth2 con JWT firmado mediante HS256. La aplicaciÃ³n es stateless: no crea sesiones HTTP y todas las rutas son privadas salvo `POST /api/auth/login` y las rutas explÃ­citas de Swagger/OpenAPI.

El inicio de sesiÃ³n recibe `usuario` y `contrasena` y devuelve `accessToken`, `tokenType` y `expiresIn`. Las contraseÃ±as se almacenan Ãºnicamente como hashes BCrypt. Los roles `ADMINISTRADOR` y `CONSULTA` agrupan permisos, pero `POST /api/courses` se autoriza mediante `hasAuthority("courses:write")`.

Variables: `AUTH_JWT_SECRET`, `AUTH_JWT_ISSUER`, `AUTH_JWT_ACCESS_TOKEN_TTL`, `AUTH_DOCUMENTATION_PUBLIC`, `AUTH_BOOTSTRAP_ENABLED`, `AUTH_ADMIN_USERNAME`, `AUTH_ADMIN_PASSWORD`, `AUTH_READER_USERNAME` y `AUTH_READER_PASSWORD`. La clave JWT debe tener al menos 32 bytes y nunca debe versionarse.

Para crear usuarios de demostraciÃ³n, configura las credenciales y activa temporalmente `AUTH_BOOTSTRAP_ENABLED=true`. El arranque crea cada usuario solo si no existe y genera el hash BCrypt; no sobrescribe usuarios existentes. V6 no contiene credenciales ni hashes reales.

Las solicitudes reproducibles estÃ¡n en [http/ejercicio-4.http](http/ejercicio-4.http) y la evidencia sanitizada en [http/ejercicio-4-evidencia.md](http/ejercicio-4-evidencia.md). `401` representa autenticaciÃ³n ausente o invÃ¡lida; `403` representa autenticaciÃ³n vÃ¡lida sin `courses:write`. Ambos usan `application/problem+json`.

Las rutas pÃºblicas definitivas son `POST /api/auth/login` y, Ãºnicamente cuando `AUTH_DOCUMENTATION_PUBLIC=true`, las rutas explÃ­citas de Swagger/OpenAPI (`/swagger-ui/**`, `/swagger-ui.html`, `/openapi.yaml` y `/v3/api-docs/**`). Por defecto la documentaciÃ³n tambiÃ©n requiere autenticaciÃ³n. Para una demostraciÃ³n acadÃ©mica se puede activar esa variable junto con el arranque de la aplicaciÃ³n.

`V4__add_available_places_to_courses.sql` agrega e inicializa `available_places` como capacidad menos inscripciones existentes y aplica restricciones de rango. `V5__add_assigned_at_to_inscripciones.sql` agrega `assigned_at` como `TIMESTAMPTZ`, regulariza registros anteriores con la fecha de migración y crea el índice `(course_id, assigned_at)`. La fecha regularizada no representa necesariamente la fecha histórica real.

| Archivo                        | Qué establece                                                                                    | Dónde se utiliza                                                                         |
| ------------------------------ | ------------------------------------------------------------------------------------------------ | ---------------------------------------------------------------------------------------- |
| `V1__create_students.sql`      | Tabla `students`, clave de identidad, campos obligatorios y carné único.                         | La entidad mapea la fila y el registro traduce conflictos de carné.                      |
| `V2__create_courses.sql`       | Tabla `courses`, código único y capacidad mayor que cero.                                        | La entidad mapea la capacidad y la asignación la compara con el conteo de inscripciones. |
| `V3__create_inscripciones.sql` | Tabla `inscripciones`, claves foráneas, unicidad del par estudiante y curso, e índice por curso. | El repositorio comprueba el par, cuenta por curso y recupera los cursos del estudiante.  |

Flyway ordena las migraciones por versión y registra su ejecución. Hibernate valida los mapeos contra el esquema existente. Las fechas regularizadas por V5 representan la fecha de ejecución de la migración, no necesariamente la fecha histórica real de asignación.

## Ejercicio 5: imagen, health check y logging JSON

### Cierre definitivo y evidencias publicadas

La imagen publicada es [`karlamatias/academic-api:v0.5.0`](https://hub.docker.com/r/karlamatias/academic-api). El digest del manifiesto publicado verificado el 23 de diciembre de 2026 es:

```text
sha256:f1b13fe58b95ecb6e495b9adae6e9924d20046e72e45896a8e67beb4a823831d
```

La imagen usa Dockerfile multi-stage, Java 25 y Maven Wrapper. La etapa runtime usa el usuario no root `aplicacion`, UID `10001` y GID `999`. El puerto interno es `8080` y Compose publica `8090` mediante `API_PORT`.

Compose usa `image:` sin `build:`, conserva PostgreSQL 18, su volumen persistente y el health check. Para descargar y ejecutar la imagen publicada:

```powershell
Copy-Item .env.example .env
docker compose pull api
docker compose up -d postgres
docker compose up -d api
docker compose ps
```

El perfil `json` activa logging estructurado JSON. Cada petición genera o conserva `X-Correlation-Id`; no se registran contraseñas, tokens, cookies, cuerpos ni autorización. Las respuestas de seguridad declaran UTF-8. Actuator expone exclusivamente `health`, sin detalles ni componentes internos.

Respuesta real de `GET /actuator/health`:

```json
{"status":"UP"}
```

Registro JSON real, reconstruido con `ConvertFrom-Json`:

```json
{
  "@timestamp": "2026-12-23T15:09:35.809673938Z",
  "@version": "1",
  "message": "Petición HTTP finalizada método=GET ruta=/actuator/health estado=200 duraciónMs=16",
  "logger_name": "com.academic_api.shared.observability.CorrelacionPeticionFilter",
  "thread_name": "http-nio-8080-exec-3",
  "level": "INFO",
  "level_value": 20000,
  "correlationId": "e5-verificacion-final"
}
```

Pruebas reales:

```text
Tests run: 58
Failures: 0
Errors: 0
Skipped: 0
BUILD SUCCESS
```

La configuración final conserva el puerto interno `8080` y parametriza el puerto externo con `API_PORT`, predeterminado en `8090`. Actuator expone solamente `health`; los probes automáticos están deshabilitados, se ocultan detalles y componentes, y PostgreSQL permanece incluido en el health check.

`clean verify` terminó realmente con 58 pruebas, 0 fallos y 0 errores, usando Testcontainers con PostgreSQL 18.7 y las seis migraciones. Se verificaron Actuator, JWT, 401/403 con correlación, IDs válidos e inválidos y limpieza de MDC.

Las respuestas Problem Details establecen UTF-8 explícito. La salida con caracteres incorrectos observada anteriormente correspondía a la representación de PowerShell, no al contrato HTTP de la aplicación.

Después de estos cambios se inició la reconstrucción de la imagen local, pero el builder quedó descargando dependencias en `dependency:go-offline`; por eso no se declara como evidencia una imagen posterior ni una publicación en Docker Hub.

La entrega E5 utiliza `karlamatias/academic-api:v0.5.0`, Dockerfile multi-stage y el
usuario no root `aplicacion`. Compose consume la imagen con `image:` y espera PostgreSQL.

```powershell
Copy-Item .env.example .env
.\mvnw.cmd clean verify
docker build -t karlamatias/academic-api:v0.5.0 .
docker compose pull api
docker compose up -d
```

El perfil `json` activa logging estructurado nativo de Spring Boot. `X-Correlation-Id`
y MDC `correlationId` identifican cada petición; solo se registran método, ruta, estado
y duración, sin tokens, contraseñas, cookies, cuerpos ni autorización.

El único endpoint Actuator expuesto es `GET /actuator/health`, sin detalles internos:

```json
{"status":"UP"}
```

karlamatias/academic-api:v0.5.0`.
