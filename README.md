# API académica

API REST para registrar estudiantes y cursos, asignar cursos con control de cupos y consultar las inscripciones de un estudiante.

## Requisitos y tecnologías

- JDK 25 con `JAVA_HOME` configurado o `java` disponible en el entorno.
- Maven Wrapper incluido. La primera ejecución puede descargar Maven y sus dependencias.
- Spring Boot 4.2.0, Spring Data JPA, Hibernate, H2, Flyway, Jakarta Bean Validation y Lombok.
- JUnit, Mockito y MockMvc para las pruebas. Springdoc OpenAPI 3.2.1 y Swagger UI para el contrato.

## Compilación, ejecución y pruebas

Desde la raíz del proyecto en PowerShell:

```powershell
.\mvnw.cmd clean verify
.\mvnw.cmd spring-boot:run
```

`clean verify` compila, ejecuta las pruebas y empaqueta el JAR. Para ejecutar solo las pruebas, usa `.\mvnw.cmd test`. En Linux o macOS, usa `./mvnw` con los mismos objetivos. Las pruebas de integración aplican las tres migraciones sobre una base H2 en memoria.

Con la aplicación en ejecución:

| Recurso          | Dirección                                                                                  |
| ---------------- | ------------------------------------------------------------------------------------------ |
| Swagger UI       | [http://localhost:8080/swagger-ui/index.html](http://localhost:8080/swagger-ui/index.html) |
| Contrato OpenAPI | [http://localhost:8080/openapi.yaml](http://localhost:8080/openapi.yaml)                   |

## Endpoints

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

Cada módulo de `com.academic_api` tiene un modelo de dominio Java puro y un paquete `infrastructure.persistence` con entidades JPA, repositorios Spring Data y mappers explícitos.

- **VSA** agrupa los archivos por operación dentro de `features`. Los módulos son `estudiante`, `curso` e `inscripcion`. El manejo uniforme de errores está en `shared.errors`.
- **REPR** define los límites HTTP. El Endpoint valida el Request, construye un Command o Query, delega al Handler y convierte el Result en Response. La consulta toma su entrada del parámetro de ruta.
- **Command/Query y Handler** separan las escrituras de la lectura. Cada caso de uso tiene un Handler con `handle()`. Los Handlers usan directamente los repositorios JPA de infraestructura para mantener el flujo sencillo.
- **Persistencia** mantiene las claves foráneas y las restricciones únicas de Flyway. La asignación toma un bloqueo pesimista de escritura sobre el curso y cuenta las inscripciones dentro de la misma transacción. Las solicitudes para un mismo curso se serializan incluso cuando aún quedan cupos.
- **Conflictos de registro** se detectan con una consulta previa. Si dos escrituras pasan esa comprobación, una restricción única de H2 resuelve la carrera. El Handler comprueba SQLSTATE y la restricción específica antes de traducir el error a `409`.
- **OpenAPI** se mantiene en un solo contrato YAML que Swagger UI consume directamente. Al cambiar el contrato HTTP, actualiza ese archivo y las pruebas correspondientes.

### Migraciones de Flyway

| Archivo                        | Qué establece                                                                                    | Dónde se utiliza                                                                         |
| ------------------------------ | ------------------------------------------------------------------------------------------------ | ---------------------------------------------------------------------------------------- |
| `V1__create_students.sql`      | Tabla `students`, clave de identidad, campos obligatorios y carné único.                         | La entidad mapea la fila y el registro traduce conflictos de carné.                      |
| `V2__create_courses.sql`       | Tabla `courses`, código único y capacidad mayor que cero.                                        | La entidad mapea la capacidad y la asignación la compara con el conteo de inscripciones. |
| `V3__create_inscripciones.sql` | Tabla `inscripciones`, claves foráneas, unicidad del par estudiante y curso, e índice por curso. | El repositorio comprueba el par, cuenta por curso y recupera los cursos del estudiante.  |

Flyway ordena las migraciones por versión y registra su ejecución. Hibernate valida los mapeos contra el esquema existente. 
