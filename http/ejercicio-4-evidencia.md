# Evidencia del Ejercicio 4

Las solicitudes se ejecutaron contra la aplicación local con PostgreSQL y con usuarios creados mediante el bootstrap de demostración. Los tokens y las contraseñas se omitieron deliberadamente.

## Acceso válido

```text
POST /api/courses
Authorization: Bearer <token omitido>
HTTP/1.1 201 Created
```

## Sin autenticación

```text
POST /api/courses
HTTP/1.1 401 Unauthorized
Content-Type: application/problem+json

{
  "type": "about:blank",
  "title": "No autenticado",
  "status": 401,
  "detail": "Se requiere autenticación para acceder a este recurso.",
  "instance": "/api/courses"
}
```

## Sin permiso

```text
POST /api/courses
Authorization: Bearer <token de CONSULTA omitido>
HTTP/1.1 403 Forbidden
Content-Type: application/problem+json

{
  "type": "about:blank",
  "title": "Acceso denegado",
  "status": 403,
  "detail": "El usuario autenticado no posee el permiso requerido.",
  "instance": "/api/courses"
}
```
