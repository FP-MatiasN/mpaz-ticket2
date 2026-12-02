# Despliegue: Neon + Render + APK firmado

Orden recomendado: **1) Neon → 2) Render → 3) conectar la app → 4) APK firmado**.

La app **no** se conecta directo a Neon. El camino es:

```
App Android  →  microservicio (Render)  →  base de datos (Neon)
```

## 1. Base de datos en Neon

1. Entra a neon.com, crea una cuenta y presiona **Create project** (nombre `mpaz-ticket`, la región más cercana disponible).
2. En el panel del proyecto presiona **Connect**. Desactiva la opción **Connection pooling** (usaremos la conexión directa).
3. Copia la cadena de conexión. Se ve así:

   `postgresql://USUARIO:CLAVE@ep-xxxx.region.aws.neon.tech/neondb?sslmode=require`

4. Con ella armas **tres valores** que usarás en Render:

   | Variable | Valor |
   |---|---|
   | `DB_URL` | `jdbc:postgresql://ep-xxxx.region.aws.neon.tech/neondb?sslmode=require` (sin usuario ni clave) |
   | `DB_USER` | el `USUARIO` de la cadena |
   | `DB_PASSWORD` | la `CLAVE` de la cadena |

No tienes que crear tablas: Spring Boot crea `usuarios` y `tickets` solo la primera vez que arranca.

**Importante:** no escribas estos valores en ningún archivo del proyecto. El repositorio es público y la clave quedaría expuesta.

## 2. Microservicios en Render

Haz esto **dos veces**, una por cada microservicio.

1. Sube el proyecto a GitHub (con la carpeta `microservicios/`).
2. En render.com: **New → Web Service** y conecta tu repositorio de GitHub.
3. Completa:

   | Campo | ms-usuarios | ms-tickets |
   |---|---|---|
   | Name | `mpaz-ms-usuarios` | `mpaz-ms-tickets` |
   | Root Directory | `microservicios/ms-usuarios` | `microservicios/ms-tickets` |
   | Language / Runtime | Docker | Docker |
   | Instance Type | Free | Free |

   Render encuentra el `Dockerfile` dentro del Root Directory.
4. En **Environment Variables** agrega `DB_URL`, `DB_USER` y `DB_PASSWORD` (los tres valores de Neon).
5. En **Advanced → Health Check Path** escribe `/health`.
6. Presiona **Create Web Service**. La primera compilación tarda varios minutos.
7. Cuando diga **Live**, abre en el navegador `https://TU-SERVICIO.onrender.com/health`. Debe responder `ms-usuarios OK` (o `ms-tickets OK`).

Si el nombre ya está ocupado, Render le agrega letras al final: usa siempre la URL exacta que te muestra.

### Probar los endpoints (opcional, con Postman o el navegador)

- `GET https://TU-MS-TICKETS.onrender.com/api/tickets` → debe devolver `[]`.
- `POST https://TU-MS-USUARIOS.onrender.com/api/usuarios/register` con el cuerpo JSON:

  ```json
  {"name":"Ana","email":"ana@escuela.cl","role":"Funcionario","password":"123456"}
  ```

## 3. Conectar la app

Abre `app/src/main/java/com/example/mpazticket/data/remote/ApiConfig.kt` y reemplaza las dos URL por las tuyas. Deben terminar con `/`:

```kotlin
const val USUARIOS_URL = "https://TU-MS-USUARIOS.onrender.com/"
const val TICKETS_URL = "https://TU-MS-TICKETS.onrender.com/"
```

Ejecuta la app (Run). Registra un usuario y crea un ticket: en Neon, en **Tables**, deberías ver las filas.

### Plan gratis: qué esperar

- Render duerme el servicio tras 15 minutos sin uso. La primera llamada puede tardar hasta 1 minuto (la app lo avisa en pantalla).
- Neon también suspende la base cuando está inactiva y la despierta sola en unos segundos.
- **Antes de presentar:** abre en el navegador los dos `/health` unos 2 minutos antes, para que estén despiertos.

## 4. APK firmado

1. En Android Studio: **Build → Generate Signed App Bundle / APK → APK → Next**.
2. **Create new...** para crear la llave:
   - *Key store path*: `app/mpaz-ticket.jks` (guárdala dentro de la carpeta `app` del proyecto).
   - Elige una contraseña del keystore, alias `mpaz` y contraseña de la llave.
   - Rellena los datos del certificado (nombre y país `CL`).
3. Elige el build variant **release** y marca V1 y V2. Presiona **Create**.
4. Copia `app/keystore.properties.example` como `app/keystore.properties` y escribe tus claves. Con eso `./gradlew assembleRelease` firma solo.
5. El APK queda en `app/release/` (o `app/build/outputs/apk/release/app-release.apk`). Cópialo a la carpeta `release/` del repositorio.
6. Instálalo en tu teléfono para comprobar que funciona y toma las capturas del APK y del `.jks` para el README (`capturas/`).

Estas claves en un repositorio público solo son aceptables porque es un trabajo académico y lo pide la pauta. Nunca lo hagas con una app real.

## 5. Subir los cambios a GitHub

```
git rm -r --cached app/build   (solo si ya se subió esa carpeta)
git add .
git commit -m "Integra microservicios, API externa y pruebas"
git push
```

Cada integrante debe hacer sus propios commits con su cuenta (la pauta evalúa los commits por persona).

## Lista de entrega

- [ ] Repositorio público (o con acceso al docente) con la app y los microservicios.
- [ ] `README.md` completo (integrantes, endpoints, capturas del APK y del .jks).
- [ ] Trello con tareas distribuidas entre ambos y el docente agregado.
- [ ] Commits de cada integrante en la app y en los microservicios.
- [ ] `release/app-release.apk` y `app/mpaz-ticket.jks`.
- [ ] Código subido a AVA por un solo integrante, y enlace individual activado por cada uno.
- [ ] Sin cambios en el repositorio después de la fecha límite (la pauta pone nota 1.0 si los hay).
