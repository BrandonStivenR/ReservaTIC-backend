---
title: "ReservaTIC – Documentación de los servicios web"
subtitle: "Evidencia GA7-220501096-AA5-EV03. Diseño y desarrollo de servicios web – proyecto"
author: "Brandon Stiven Robles Lozada – Ficha 3336092"
date: "26 de noviembre de 2026"
---

# 1. Descripción general

**ReservaTIC** es un sistema web institucional para la gestión y reserva de ambientes de formación TIC (salas de sistemas, laboratorios de redes y aulas especializadas). Centraliza la disponibilidad de los espacios, evita cruces de horarios y permite a instructores y coordinadores registrar, consultar, actualizar y cancelar reservas asociadas a una ficha de formación, con trazabilidad del estado de cada solicitud (**PENDIENTE**, **CONFIRMADA** o **CANCELADA**).

Este documento describe los cuatro grupos de servicios web (API REST) del back-end:

| # | Servicio | Ruta base | Función |
|---|---|---|---|
| 1 | Autenticación | `/api/auth` | Registro e inicio de sesión |
| 2 | Usuarios | `/api/usuarios` | Consulta, actualización y eliminación de usuarios |
| 3 | Ambientes TIC | `/api/ambientes` | CRUD de los espacios de formación |
| 4 | Reservas | `/api/reservas` | CRUD de reservas, confirmar, cancelar y control de cruces |

## 1.1 Datos técnicos

| Elemento | Valor |
|---|---|
| Lenguaje y framework | Java 21 · Spring Boot 4.0.9 |
| Paquete base | `com.reservatic` |
| Arquitectura | Por capas: `model`, `repository`, `service`, `controller` (más `dto`, `exception` y `config`) |
| Puerto | 8081 (`http://localhost:8081`) |
| Formato | JSON (`Content-Type: application/json`) |
| Persistencia | Relacional con JPA/Hibernate. H2 en archivo por defecto (sin instalar nada); cambio a MySQL con `application.properties` |
| Seguridad de contraseñas | BCrypt (nunca se guarda ni se devuelve la contraseña) |

## 1.2 Modelo de datos

- **usuarios**: `id`, `nombre`, `usuario` (único), `contrasena_hash`, `rol` (INSTRUCTOR | ADMINISTRADOR).
- **ambientes**: `id`, `codigo` (único), `nombre`, `capacidad`, `ubicacion`, `estado` (DISPONIBLE | MANTENIMIENTO).
- **reservas**: `id`, `ambiente_id`, `responsable_id`, `ficha`, `fecha`, `hora_inicio`, `hora_fin`, `estado` (PENDIENTE | CONFIRMADA | CANCELADA).

Una reserva pertenece a un ambiente y a un usuario responsable (relaciones muchos a uno).

# 2. Convenciones generales

## 2.1 Códigos de estado HTTP

| Código | Significado | Cuándo se usa |
|---|---|---|
| 200 OK | Operación exitosa | Consultas, actualizaciones, confirmar, cancelar, login |
| 201 Created | Recurso creado | Registro, crear ambiente, crear reserva |
| 204 No Content | Eliminado correctamente | DELETE exitoso (sin cuerpo) |
| 400 Bad Request | Datos inválidos | Validaciones, JSON mal formado, fecha u hora con formato incorrecto, parámetro no válido |
| 401 Unauthorized | Credenciales incorrectas | Login fallido |
| 404 Not Found | No existe el recurso | Id inexistente (o ambiente/usuario inexistente al reservar) |
| 409 Conflict | Choca con el estado actual | Duplicados, cruce de horario, ambiente en mantenimiento, eliminar algo con reservas, cambio de estado no permitido |

## 2.2 Formato de los errores

Todos los errores responden un JSON con un mensaje:

```json
{ "mensaje": "El usuario ya está registrado." }
```

## 2.3 Formatos de datos

- **Fecha:** `AAAA-MM-DD` (ejemplo: `2027-03-15`).
- **Hora:** `HH:mm` (ejemplo: `08:00`).
- **Estados y roles:** en MAYÚSCULAS (`PENDIENTE`, `DISPONIBLE`, `INSTRUCTOR`...).

# 3. Servicio de Autenticación (`/api/auth`)

## 3.1 Registrar usuario

`POST /api/auth/registro`

| Campo | Tipo | Obligatorio | Regla |
|---|---|---|---|
| `nombre` | texto | Sí | 3 a 100 caracteres |
| `usuario` | texto | Sí | 3 a 30 caracteres: letras, números, `.`, `-`, `_`. Se guarda en minúsculas |
| `contrasena` | texto | Sí | Mínimo 6 caracteres. Se guarda cifrada con BCrypt |
| `rol` | texto | No | `INSTRUCTOR` (por defecto) o `ADMINISTRADOR` |

**Ejemplo de petición**

```json
{
  "nombre": "Brandon Robles",
  "usuario": "brandon",
  "contrasena": "Clave123",
  "rol": "INSTRUCTOR"
}
```

**Respuestas**

| Código | Cuerpo |
|---|---|
| 201 | `{"mensaje":"Usuario registrado correctamente.","usuario":{"id":2,"nombre":"Brandon Robles","usuario":"brandon","rol":"INSTRUCTOR"}}` |
| 400 | Mensaje de la regla incumplida |
| 409 | `{"mensaje":"El usuario ya está registrado."}` |

## 3.2 Iniciar sesión

`POST /api/auth/login`

| Campo | Tipo | Obligatorio |
|---|---|---|
| `usuario` | texto | Sí |
| `contrasena` | texto | Sí |

```json
{ "usuario": "brandon", "contrasena": "Clave123" }
```

| Código | Cuerpo |
|---|---|
| 200 | `{"mensaje":"Autenticación satisfactoria.","usuario":{"id":2,"nombre":"Brandon Robles","usuario":"brandon","rol":"INSTRUCTOR"}}` |
| 401 | `{"mensaje":"Error en la autenticación."}` |

El mensaje de error es el mismo si falla el usuario o la contraseña, para no dar pistas a un atacante.

# 4. Servicio de Usuarios (`/api/usuarios`)

El alta de usuarios se hace con `/api/auth/registro`. Este servicio administra los usuarios existentes. Nunca devuelve contraseñas.

| Método | Ruta | Descripción | Respuestas |
|---|---|---|---|
| GET | `/api/usuarios` | Lista todos los usuarios | 200 |
| GET | `/api/usuarios/{id}` | Consulta un usuario | 200 · 404 |
| PUT | `/api/usuarios/{id}` | Actualiza nombre, contraseña y/o rol | 200 · 400 · 404 |
| DELETE | `/api/usuarios/{id}` | Elimina un usuario | 204 · 404 · 409 |

**Actualizar (PUT).** Todos los campos son opcionales; los que no se envíen no se modifican.

```json
{ "nombre": "Brandon Stiven Robles", "contrasena": "NuevaClave456", "rol": "ADMINISTRADOR" }
```

**Respuesta 200**

```json
{ "id": 2, "nombre": "Brandon Stiven Robles", "usuario": "brandon", "rol": "ADMINISTRADOR" }
```

**Eliminar.** Responde 409 (`No se puede eliminar el usuario porque tiene reservas asociadas.`) si el usuario es responsable de alguna reserva.

# 5. Servicio de Ambientes TIC (`/api/ambientes`)

| Método | Ruta | Descripción | Respuestas |
|---|---|---|---|
| GET | `/api/ambientes` | Lista los ambientes. Filtro opcional `?estado=DISPONIBLE` o `?estado=MANTENIMIENTO` | 200 · 400 |
| GET | `/api/ambientes/{id}` | Consulta un ambiente | 200 · 404 |
| POST | `/api/ambientes` | Crea un ambiente | 201 · 400 · 409 |
| PUT | `/api/ambientes/{id}` | Actualiza un ambiente | 200 · 400 · 404 · 409 |
| DELETE | `/api/ambientes/{id}` | Elimina un ambiente | 204 · 404 · 409 |

**Campos (POST y PUT)**

| Campo | Tipo | Obligatorio | Regla |
|---|---|---|---|
| `codigo` | texto | Sí | 2 a 20 caracteres: letras, números o guion. Se guarda en mayúsculas. Único |
| `nombre` | texto | Sí | 3 a 100 caracteres |
| `capacidad` | número | Sí | Entre 1 y 500 |
| `ubicacion` | texto | Sí | Máximo 100 caracteres |
| `estado` | texto | No | `DISPONIBLE` (por defecto) o `MANTENIMIENTO` |

**Ejemplo de petición**

```json
{
  "codigo": "SIS-02",
  "nombre": "Sala de Sistemas 2",
  "capacidad": 28,
  "ubicacion": "Bloque A - Piso 2",
  "estado": "DISPONIBLE"
}
```

**Respuesta 201**

```json
{
  "id": 4,
  "codigo": "SIS-02",
  "nombre": "Sala de Sistemas 2",
  "capacidad": 28,
  "ubicacion": "Bloque A - Piso 2",
  "estado": "DISPONIBLE"
}
```

**Reglas de negocio**

- No se pueden repetir códigos de ambiente (409).
- Un ambiente con reservas asociadas no se puede eliminar (409): se recomienda cambiarlo a `MANTENIMIENTO`.
- Un ambiente en `MANTENIMIENTO` no admite nuevas reservas activas.

# 6. Servicio de Reservas (`/api/reservas`)

| Método | Ruta | Descripción | Respuestas |
|---|---|---|---|
| GET | `/api/reservas` | Lista las reservas. Filtros opcionales `?estado=` y `?ambienteId=` (se pueden combinar) | 200 · 400 |
| GET | `/api/reservas/{id}` | Consulta una reserva | 200 · 404 |
| POST | `/api/reservas` | Crea una reserva (queda PENDIENTE si no se indica estado) | 201 · 400 · 404 · 409 |
| PUT | `/api/reservas/{id}` | Actualiza una reserva | 200 · 400 · 404 · 409 |
| PATCH | `/api/reservas/{id}/confirmar` | Pasa de PENDIENTE a CONFIRMADA | 200 · 404 · 409 |
| PATCH | `/api/reservas/{id}/cancelar` | Pasa a CANCELADA y libera la franja | 200 · 404 · 409 |
| DELETE | `/api/reservas/{id}` | Elimina definitivamente la reserva | 204 · 404 |

**Campos (POST y PUT)**

| Campo | Tipo | Obligatorio | Regla |
|---|---|---|---|
| `ambienteId` | número | Sí | Debe existir (404 si no) |
| `responsableId` | número | Sí | Usuario existente (404 si no) |
| `ficha` | texto | Sí | Ficha de formación: 3 a 20 caracteres (letras, números o guion) |
| `fecha` | fecha | Sí | `AAAA-MM-DD`. No puede estar en el pasado al crear |
| `horaInicio` | hora | Sí | `HH:mm` |
| `horaFin` | hora | Sí | `HH:mm`, posterior a `horaInicio` |
| `estado` | texto | No | `PENDIENTE` (por defecto al crear), `CONFIRMADA` o `CANCELADA`. En PUT, si no se envía conserva el actual |

**Ejemplo de petición**

```json
{
  "ambienteId": 1,
  "responsableId": 2,
  "ficha": "3336092",
  "fecha": "2027-03-15",
  "horaInicio": "08:00",
  "horaFin": "10:00"
}
```

**Respuesta 201**

```json
{
  "id": 1,
  "ambienteId": 1,
  "ambienteNombre": "Sala de Sistemas 1",
  "responsableId": 2,
  "responsableNombre": "Brandon Robles",
  "ficha": "3336092",
  "fecha": "2027-03-15",
  "horaInicio": "08:00:00",
  "horaFin": "10:00:00",
  "estado": "PENDIENTE"
}
```

## 6.1 Regla anti-cruces

Antes de crear o actualizar una reserva activa, el servicio verifica que **no exista otra reserva PENDIENTE o CONFIRMADA** en el mismo ambiente y fecha cuyo horario se traslape. Dos franjas se cruzan cuando `inicio existente < fin nuevo` **y** `fin existente > inicio nuevo`.

| Reserva existente | Reserva nueva | Resultado |
|---|---|---|
| 08:00 – 10:00 | 09:00 – 11:00 | **409** (se cruzan) |
| 08:00 – 10:00 | 10:00 – 12:00 | 201 (contigua, no se cruza) |
| 08:00 – 10:00 (CANCELADA) | 08:00 – 10:00 | 201 (la cancelada no ocupa el ambiente) |

Mensaje de error: `Ya existe una reserva pendiente o confirmada en ese ambiente, fecha y horario.`

## 6.2 Trazabilidad de estados

| Acción | Estado resultante | Restricción |
|---|---|---|
| Crear | PENDIENTE | — |
| Confirmar | CONFIRMADA | Solo desde PENDIENTE (409 en otro caso) |
| Cancelar | CANCELADA | No si ya está cancelada (409). La reserva queda en el historial |
| Eliminar | (se borra) | Uso administrativo; para conservar historial, use cancelar |

# 7. Datos iniciales

Al arrancar con la base de datos vacía se cargan datos para poder probar de inmediato:

- Usuario administrador: `admin` / `Admin123` (rol ADMINISTRADOR). **Cambiar la contraseña antes de un uso real.**
- Ambientes: `SIS-01` Sala de Sistemas 1, `RED-01` Laboratorio de Redes y `AUL-01` Aula Especializada TIC.

# 8. Ejecución y pruebas

```bash
./mvnw spring-boot:run        # en Windows: mvnw.cmd spring-boot:run
```

Si el proyecto no trae `mvnw`, abrirlo en VS Code o IntelliJ y ejecutar la clase `ReservaticApplication`. La API queda en `http://localhost:8081`.

Las pruebas están en `postman/reservatic.postman_collection.json` (34 peticiones con verificaciones automáticas). En Postman: **Import** → seleccionar el archivo → botón derecho sobre la colección → **Run collection**. La colección genera un sufijo aleatorio para usuario y código de ambiente, por lo que se puede ejecutar varias veces sin borrar la base de datos.

# 9. Versionamiento

El proyecto se versiona con **Git** y se publica en **GitHub** (enlace en `repositorio.txt`). El historial se organiza en commits por capa (configuración, modelo, repositorios, servicios, controladores, documentación y pruebas), siguiendo el estilo `feat:` / `docs:` / `test:`. Los comandos están en `docs/COMANDOS_GIT.txt`.
