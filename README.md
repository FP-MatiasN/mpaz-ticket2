# MPAZ Ticket

App móvil Android para reportar y dar seguimiento a problemas de mantención (infraestructura, mobiliario y tecnología) en la Escuela Marcela Paz.

> Asignatura DSY1105 · Desarrollo de Aplicaciones Móviles · Evaluación Parcial 4

## 1. Integrantes

| Nombre | Rol en el proyecto |
|---|---|
| (completar) | (por ejemplo: app móvil / microservicios / pruebas) |
| (completar) | (completar) |

## 2. Contexto

Hoy los problemas de la escuela se informan de forma verbal, sin registro de quién reportó, dónde está el problema, su prioridad ni quién lo resuelve. MPAZ Ticket centraliza los reportes: el funcionario crea un ticket con un número y un estado, el Encargado TI y el Auxiliar lo gestionan, y el solicitante revisa el avance desde la app.

Estados del ticket: Pendiente, Revisado, Asignado, En proceso, Solucionado y Cerrado.

## 3. Funcionalidades

- Registro, inicio y cierre de sesión (usuarios guardados en la base de datos remota).
- Tres roles: Funcionario (ve solo sus tickets), Encargado TI y Auxiliar (ven todos y cambian el estado).
- CRUD de tickets: crear (con adjunto opcional), listar, cambiar estado y comentar, eliminar.
- Buscador y filtro por estado en la lista de tickets.
- Clima de Santiago en el inicio (API externa), con un consejo para el personal de mantención.
- Carga, visualización y eliminación de archivos PDF y Word (almacenamiento local).
- Diseño Material 3, formularios validados, menú lateral, barra superior e inferior y animaciones.

## 4. Arquitectura

```
App Android (Kotlin + Compose, MVVM)
 ├─ ui/            pantallas (Compose), navegación y AppViewModel
 ├─ data/repository   AuthRepository, TicketRepository, ClimaRepository
 ├─ data/remote       interfaces Retrofit (UsuariosApi, TicketsApi, ClimaApi)
 └─ data/LocalStore   sesión y documentos en el teléfono (SharedPreferences)

Microservicios (Spring Boot 3, Java 17) desplegados en Render
 ├─ ms-usuarios   registro, login y perfil
 └─ ms-tickets    CRUD de tickets

Base de datos: PostgreSQL en Neon (tablas "usuarios" y "tickets")
API externa: Open-Meteo (clima)
```

## 5. Endpoints

### ms-usuarios (`/api/usuarios`)

| Método | Ruta | Descripción |
|---|---|---|
| POST | `/api/usuarios/register` | Registra un usuario (201) |
| POST | `/api/usuarios/login` | Inicia sesión (200 o 401) |
| PUT | `/api/usuarios/perfil` | Cambia nombre y/o contraseña |
| GET | `/health` | Comprueba que el servicio está activo |

### ms-tickets (`/api/tickets`)

| Método | Ruta | Descripción |
|---|---|---|
| GET | `/api/tickets` | Lista todos los tickets (opcional `?owner=correo`) |
| GET | `/api/tickets/{id}` | Obtiene un ticket |
| POST | `/api/tickets` | Crea un ticket (201) |
| PUT | `/api/tickets/{id}` | Cambia estado y comentario |
| DELETE | `/api/tickets/{id}` | Elimina un ticket (204) |
| GET | `/health` | Comprueba que el servicio está activo |

### API externa (Retrofit)

`GET https://api.open-meteo.com/v1/forecast?latitude=-33.45&longitude=-70.67&current=temperature_2m,precipitation,weather_code&timezone=auto`

## 6. Pasos para ejecutar

1. Desplegar los microservicios en Render con la base de datos en Neon (ver `DESPLIEGUE.md`).
2. Escribir las URL de Render en `app/src/main/java/com/example/mpazticket/data/remote/ApiConfig.kt`.
3. Abrir la carpeta del proyecto en Android Studio, esperar el Gradle Sync y presionar Run (emulador o teléfono con depuración USB).
4. Pruebas unitarias: botón derecho en `app/src/test` → Run Tests (o `./gradlew testDebugUnitTest`).

Nota: Render (plan gratis) duerme los servicios tras 15 minutos sin uso; la primera llamada puede tardar hasta 1 minuto.

## 7. Pruebas unitarias

JUnit 4 + MockK + kotlinx-coroutines-test, sobre ViewModel, repositorios y la lógica del modelo (`app/src/test`). Se simulan (mock) los servicios Retrofit y el almacenamiento local, por lo que no necesitan internet.

## 8. APK firmado

El APK firmado está en la carpeta `release/` y la llave en `app/mpaz-ticket.jks`; la configuración de firma está en `app/build.gradle.kts` y `app/keystore.properties`. Pasos de generación en `DESPLIEGUE.md`.

| Captura | Archivo |
|---|---|
| APK firmado | `capturas/apk-firmado.png` (completar) |
| Llave .jks | `capturas/jks.png` (completar) |

## 9. Planificación y trabajo en equipo

- Trello: (pegar el enlace del tablero)
- Commits por integrante: ver la pestaña Commits / Contributors de este repositorio.
