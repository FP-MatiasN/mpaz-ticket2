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

---

# Preguntas y respuestas para la defensa (versión con reservas y modo sin conexión)

> Cómo usarlas: responde en voz alta y, cuando la pregunta diga **MUESTRA**, abre el archivo o la pantalla indicada. El profesor valora que no solo expliques, sino que muestres dónde está.

## A. Datos y almacenamiento

**¿Dónde se guardan los datos del usuario? (MUESTRA)**
Hay dos lugares, y conviene decir ambos:
1. **Base de datos remota (Neon, PostgreSQL):** el correo, nombre, rol y la contraseña (encriptada con BCrypt) viven en la tabla `usuarios`. La app no habla directo con la base: pasa por el microservicio `ms-usuarios` (Spring Boot en Render). *Muestra:* Neon → **Tables** → `usuarios`, y en el código `UsuarioService.java`.
2. **Almacenamiento local del teléfono (SharedPreferences):** la sesión del usuario, los documentos adjuntos y la copia sin conexión. *Muestra:* `data/LocalStore.kt` (archivo interno `mpaz_ticket_db`). Para verlo en vivo: Android Studio → **View → Tool Windows → Device Explorer** → `data/data/com.example.mpazticket/shared_prefs/mpaz_ticket_db.xml`.

**¿Se guarda la contraseña en el teléfono?**
No en texto. Para poder entrar sin internet se guarda un *hash* PBKDF2 con sal aleatoria (`ClaveLocal.kt`), y solo después de un login correcto en línea. En Neon se guarda con BCrypt.

**¿Qué diferencia hay entre la base remota y el almacenamiento local?**
La remota (Neon) es la fuente de verdad: la comparten todos los usuarios y sobrevive aunque se desinstale la app. La local es una copia y preferencias en el teléfono: permite trabajar sin internet y recordar la sesión.

**¿Por qué SharedPreferences y no Room?**
Los datos locales son pocos y simples (sesión, lista de documentos, copia de tickets); la información importante está en la base remota. Room sería lo siguiente si la copia local creciera.

## B. Permisos y AndroidManifest

**¿Dónde se dan los permisos a la app? (MUESTRA)**
En `app/src/main/AndroidManifest.xml` (carpeta **manifests**), con etiquetas `<uses-permission>`. La app declara dos:
- `INTERNET`: conectarse a los microservicios en Render y a la API de clima.
- `ACCESS_NETWORK_STATE`: saber si hay internet (modo avión, wifi, datos) para activar el modo sin conexión.
Ambos son permisos "normales": se conceden al instalar, no hay que pedirlos en pantalla.

**¿Cómo accede la app a los archivos del teléfono sin pedir permiso de almacenamiento?**
Usa el **selector de archivos del sistema** (`OpenDocument`, Storage Access Framework). El usuario elige el archivo y Android le da acceso solo a ese archivo; por eso no hace falta `READ_EXTERNAL_STORAGE`. *Muestra:* `rememberFilePicker` en `ui/components` y los adjuntos en `DocumentosScreen`.

**¿Cómo agrega la reserva al calendario del teléfono sin permisos de calendario?**
Con un `Intent` (`ACTION_INSERT` + `CalendarContract`): abre la app Calendario con el evento ya escrito y el usuario lo confirma. Es un recurso nativo y no requiere `WRITE_CALENDAR`. *Muestra:* `agregarAlCalendario` en `ui/components/Calendario.kt` y el botón "Agregar al calendario del teléfono" en un ticket.

**¿Qué más hay en el Manifest?**
La actividad principal `MainActivity` (con el filtro `MAIN/LAUNCHER` que la hace la pantalla de inicio), el nombre, ícono y tema de la app.

## C. Reserva: calendario, espacio, sala y módulo

**¿Qué datos lleva ahora un ticket?**
Además de categoría, prioridad y descripción: **espacio** de la escuela, **N° de sala (1 a 50)**, **fecha de reserva** y **módulo horario** (8 módulos con su hora de inicio y fin). *Muestra:* `NuevoTicketScreen` en `TicketScreens.kt` y la clase `Ticket` en `Models.kt`.

**¿Cómo funciona el calendario?**
Es el `DatePicker` de Material 3 (`DateField` en `Calendario.kt`). Solo deja elegir desde hoy y de lunes a viernes (`esFechaReservable`). La fecha viaja como texto `AAAA-MM-DD`.

**¿Por qué la sala solo aparece en algunos espacios?**
Solo "Sala de clases" y "Laboratorio de computación" tienen salas numeradas; en Biblioteca o Gimnasio no tiene sentido. La función `usaSala` decide, y el microservicio aplica la misma regla.

**¿Qué validaciones tiene el formulario? (MUESTRA)**
`validarReserva` en `Models.kt` devuelve un mensaje por campo: fecha vacía, anterior a hoy o fin de semana; sala fuera de 1–50; módulo no elegido. Cada error aparece bajo su campo (`FieldError`). Está probada en `ModelsTest.kt`.

**¿Qué pasa si dos personas reservan la misma sala, día y módulo?**
El microservicio responde **409 Conflict** ("Ese espacio ya está reservado…") y la app muestra ese mensaje. Una reserva cerrada o solucionada libera el espacio. *Muestra:* `TicketService.create`.

**¿Dónde se valida: en la app o en el servidor?**
En ambos. La app da respuesta inmediata al usuario; el servidor es la defensa real, porque alguien podría llamar a la API sin pasar por la app.

## D. Modo sin conexión

**¿Qué pasa si pongo el teléfono en modo avión? (DEMUESTRA)**
La app sigue funcionando: muestra la copia local de los tickets, permite crear reservas, cambiar estados y eliminar. Aparece un aviso amarillo "Sin conexión · modo local". Los cambios quedan en una **cola** (`PendingOp`) marcados como "Guardado en el teléfono". Al volver internet, la app los envía sola y el ticket recibe su número real (MP-xxxx).

**¿Cómo detecta que no hay internet? (MUESTRA)**
Con `ConnectivityManager` (`Conectividad.kt`), por eso el permiso `ACCESS_NETWORK_STATE`. Un `NetworkCallback` avisa cada vez que se gana o pierde la conexión y `AppViewModel.onNetworkChange` cambia de modo.

**¿Dónde está la lógica? (MUESTRA)**
En `TicketRepository.kt` (`list`, `create`, `update`, `delete`, `sincronizar`). La copia y la cola se guardan con `LocalStore` a través de la interfaz `TicketCache`.

**¿Qué pasa si la reserva que hice sin conexión ya la tomó otra persona?**
Al sincronizar, el servidor responde 409; la reserva local se quita y la app avisa con un mensaje. Sin conexión, además, la app revisa su copia local para evitar repetidos.

**¿Se puede registrar una cuenta sin internet?**
No: la cuenta debe existir en el servidor. La app lo explica con un mensaje. Para **iniciar sesión** sin internet, la cuenta debe haber entrado antes en ese teléfono. Una sesión ya iniciada se mantiene aunque cierres y abras la app sin conexión.

**¿Qué pasa si el servidor de Render está dormido?**
Los errores 5xx y los cortes se tratan como "sin conexión": la app sigue con datos locales y reintenta al abrir las pantallas o con el botón *Sincronizar*.

## E. Arquitectura y buenas prácticas

**¿Cómo está organizada la app?**
`ui` (pantallas, solo dibujan) → `AppViewModel` (estado y lógica de pantalla) → `repository` (decide si habla con el servidor o con el teléfono) → `remote` (Retrofit) y `LocalStore` (local). Así la interfaz no sabe nada de la red.

**¿Dónde está la gestión de estado?**
En `AppViewModel`, con `mutableStateOf`: cuando cambia `tickets`, `sinConexion` o `pendientes`, Compose redibuja solo lo necesario.

**¿Dónde ves programación orientada a objetos?**
Clases de datos (`Ticket`, `User`), repositorios con responsabilidad única, una interfaz (`TicketCache`) con dos implementaciones (`LocalStore` y `FakeTicketCache` en las pruebas), encapsulamiento (`modoLocal` solo se modifica dentro del repositorio) y composición (el ViewModel recibe sus repositorios).

**¿Qué animaciones tiene la app?**
Contadores que suben de 0 al valor real en Inicio, transiciones entre pantallas, el ícono que late en la bienvenida y el aviso de conexión que se despliega y se contrae.

**¿Qué API externa consume?**
Open-Meteo (clima de Santiago) con Retrofit. Sin conexión muestra el último dato guardado, marcado como tal.

## F. Pruebas, APK y documentación

**¿Qué pruebas unitarias hay y cómo se ejecutan?**
JUnit y MockK en `app/src/test`. Cubren validaciones de reserva, modelo, ViewModel y el repositorio en modo sin conexión (con un servicio falso, `FakeTicketsApi`). Se ejecutan con `./gradlew test` o clic derecho en la carpeta `test` → Run.

**¿Qué es el APK firmado?**
El APK *release* firmado con tu llave (`.jks`). Android exige firma para instalar y actualizar. Se genera en Build → Generate Signed App Bundle / APK, y debe estar en la carpeta `release/`.

**¿Qué haces si te piden "mostrar dónde se guarda X"?**
Respuesta corta: *dato remoto → microservicio → Neon (muéstralo en Tables); dato local → LocalStore → SharedPreferences (muéstralo en Device Explorer).*

## G. Demostración sugerida (5 minutos)
1. Abre `/health` de los dos servicios y muestra que están "OK".
2. Inicia sesión, crea una reserva (fecha en el calendario, sala 12, módulo 3) y muestra la fila en Neon.
3. Activa **modo avión**: muestra el aviso amarillo, crea otra reserva y cambia el estado de un ticket.
4. Desactiva el modo avión: muestra que el aviso desaparece y las reservas reciben su número MP-xxxx.
5. Abre `AndroidManifest.xml` y señala los dos permisos; abre `LocalStore.kt` y `TicketRepository.kt`.
