# Guía para la defensa individual (15 minutos)

La defensa es **individual y sin ayuda de IA**. Te evalúan por lo que explicas y haces tú, y el 40 % de la nota está en la **modificación en tiempo real**. Esta guía te dice dónde está cada cosa; lo importante es que ensayes los ejercicios del final con tus propias manos.

## Mapa de la defensa (según la pauta)

| Paso de la pauta | Qué mostrar / decir | Dónde está |
|---|---|---|
| 1. Inicio y entorno | App corriendo en emulador o teléfono. Dependencias de la app (Retrofit, OkHttp, corrutinas, MockK). Microservicios: Spring Boot 3, Java 17, Maven. Variables de entorno `DB_URL`, `DB_USER`, `DB_PASSWORD`. Mostrar `/health` de ambos servicios. | `gradle/libs.versions.toml`, `app/build.gradle.kts`, `microservicios/*/pom.xml`, `application.properties` |
| 2. Arquitectura | **MVVM**: pantalla (View) → `AppViewModel` → Repository → Retrofit → microservicio. Cada capa tiene una sola responsabilidad y se puede probar por separado. En el microservicio: controller → service → repository → entidad (+ dto y exception). | `ui/screens`, `ui/AppViewModel.kt`, `data/repository`, `data/remote`; en los servicios `controller`, `service`, `repository`, `model`, `dto` |
| 3. Microservicios | **ms-usuarios**: registro, login (BCrypt) y perfil. **ms-tickets**: CRUD de tickets. Se separan porque la identidad y el negocio de tickets son responsabilidades distintas y se despliegan por separado. Mostrar un ticket creado desde la app. | `UsuarioController.java`, `TicketController.java` |
| 4. API externa | `ClimaApi` es la interfaz Retrofit y `RetrofitProvider` construye el cliente. Diferencia: la API externa es de un tercero (Open-Meteo), solo lectura, sin clave ni base de datos nuestra y no controlamos su formato; el microservicio es propio, con CRUD, base de datos y errores en nuestro formato `{"message": ...}`. | `data/remote/ApiServices.kt`, `RetrofitProvider.kt`, `ClimaRepository.kt` |
| 5. Persistencia remota | Seguir un ticket completo: botón "Enviar ticket" → `vm.createTicket` → `TicketRepository.create` → `TicketsApi` (POST) → `TicketController` → `TicketService` → JPA → tabla `tickets` en Neon. Hacer un insertar, actualizar y eliminar cuando el docente lo pida. | `TicketScreens.kt`, `AppViewModel.kt`, `TicketService.java` |
| 6. Pruebas unitarias | Ejecutar `app/src/test` (botón derecho → Run Tests). **Qué se prueba:** la lógica del ViewModel, los repositorios y las funciones del modelo. **Qué se mockea:** `UsuariosApi`, `TicketsApi`, `ClimaApi`, los repositorios (en las pruebas del ViewModel) y `LocalStore`. **Cómo:** MockK (`mockk`, `coEvery`, `coVerify`), `runTest` para las funciones suspend y `Dispatchers.setMain` para reemplazar el hilo principal. Aportan seguridad, estabilidad y confiabilidad: si cambias algo y rompes un flujo, el test falla. | `app/src/test/java/...` |
| 7. APK firmado | Mostrar el APK y el `.jks`. Pasos: Build → Generate Signed App Bundle / APK → APK → crear keystore (ruta, claves, alias, certificado) → variant release → Create. La configuración de firma está en `signingConfigs` de `build.gradle.kts`, leyendo `keystore.properties`. | `release/`, `app/mpaz-ticket.jks`, `app/build.gradle.kts` |
| 8. Colaboración | Mostrar commits y ramas en GitHub y tus tarjetas en Trello. Explica qué hiciste tú. | GitHub → Commits / Contributors; Trello |
| 9. Modificación en vivo | Ver ejercicios abajo. | — |

## Preguntas típicas

- **¿Por qué `suspend`?** Las llamadas a internet no pueden bloquear la pantalla; con corrutinas se hacen en segundo plano y la UI sigue fluida.
- **¿Qué hace `viewModelScope.launch`?** Lanza la corrutina ligada al ViewModel; si el ViewModel se destruye, se cancela.
- **¿Por qué `mutableStateOf` en el ViewModel?** Cuando el valor cambia, Compose redibuja solo lo que lo usa.
- **¿Qué hace `Resultado` / `llamar`?** Un solo lugar que traduce respuestas y errores de red a `Ok` o `Error(mensaje)`, para que el ViewModel no repita `try/catch`.
- **¿Qué pasa si no hay internet?** `llamar` captura `IOException` y devuelve un mensaje; la pantalla lo muestra.
- **¿Dónde se guarda la clave y cómo?** En la base de datos de Neon, cifrada con BCrypt en `UsuarioService`. La app nunca la guarda.
- **¿Qué guarda la app en el teléfono?** La sesión y los documentos PDF/Word (`LocalStore`, SharedPreferences).
- **¿Por qué la app no se conecta directo a Neon?** Porque pondría las claves de la base de datos dentro de la app. El microservicio es la capa segura y con reglas de negocio.
- **¿Qué hace `ddl-auto=update`?** Crea o ajusta las tablas a partir de las entidades.
- **Limitaciones que debes conocer (sé honesto si preguntan):** no usamos tokens (JWT) para proteger los endpoints, y los adjuntos de un ticket son referencias locales del teléfono, no se suben al servidor. Son mejoras para la Evaluación Final.

## Ejercicios para ensayar (hazlos tú, sin ayuda)

**1. Agregar una categoría nueva (“Seguridad”)** — 5 min
- App: `model/Models.kt` → lista `categories`.
- Microservicio: `TicketService.java` → lista `CATEGORIES`.
- Probar: crear un ticket con la categoría nueva. (Si olvidas el microservicio, el servidor responde 400: es un buen ejemplo de por qué hay validación en ambos lados.)

**2. Cambiar el largo mínimo de la descripción (10 → 15)**
- App: `TicketScreens.kt`, validación `description.trim().length < 10`.
- Microservicio: `NewTicketRequest.java`, `@Size(min = 10 ...)`.

**3. Agregar un estado nuevo (“Rechazado”)**
- App: `statuses` en `Models.kt` y color en `statusColor` de `Theme.kt`.
- Microservicio: `STATUSES` en `TicketService.java`.

**4. Nuevo endpoint: tickets por estado** — 15 min
1. `TicketRepository.java` (microservicio): `List<Ticket> findByStatusOrderByIdDesc(String status);`
2. `TicketService.java`: método `listByStatus(String status)` que llama al repositorio.
3. `TicketController.java`: `@GetMapping("/estado/{status}")` que devuelve la lista.
4. App, `ApiServices.kt` (`TicketsApi`): `@GET("api/tickets/estado/{status}") suspend fun byStatus(@Path("status") status: String): Response<List<Ticket>>`
5. `TicketRepository.kt` (app): función que use `llamar { api.byStatus(status) }`.
6. Mostrar el resultado en una pantalla o con un test.

**5. Escribir una prueba nueva**
- Ejemplo: en `ModelsTest.kt`, probar que `filterTickets` devuelve vacío cuando el texto no coincide con nada. Cópiate de las pruebas que ya existen.

**6. Corregir un error a propósito:** cambia a mano una validación (por ejemplo la contraseña mínima 6 → 8 solo en la app) y observa qué pasa; así sabes diagnosticar si te piden “corregir un error”.

## Antes de entrar

- [ ] Teléfono o emulador listo y la app instalada.
- [ ] `/health` de ambos servicios abierto 2 minutos antes (Render duerme).
- [ ] Un usuario Funcionario y uno Encargado TI ya creados.
- [ ] Android Studio abierto con el proyecto y los archivos clave en pestañas.
- [ ] Ensayo completo con cronómetro (máximo 15 min).
