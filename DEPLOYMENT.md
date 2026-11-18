# Guía de Despliegue - Alba

Esta guía explica cómo desplegar la aplicación Alba en tres servicios gratuitos:
- **Neon**: Base de datos PostgreSQL serverless
- **Render**: Backend Spring Boot
- **Vercel**: Frontend React

---

## 1. Base de Datos - Neon

### 1.1. Crear cuenta y proyecto

1. Ve a [neon.tech](https://neon.tech) y crea una cuenta gratuita
2. Crea un nuevo proyecto llamado "alba"
3. Selecciona la región más cercana (ej: AWS Tokyo, Virginia, etc.)

### 1.2. Obtener credenciales

Después de crear el proyecto, Neon te mostrará:
- **Host**: Algo como `ep-dark-valley-123456.us-east-1.aws.neon.tech`
- **Database**: `neondb` (o el nombre que elegiste)
- **Username**: `neondb_owner`
- **Password**: La contraseña que configuraste

### 1.3. URL de conexión JDBC

La URL para Spring Boot será:
```
jdbc:postgresql://<username>:<password>@<host>:5432/<database>
```

Ejemplo:
```
jdbc:postgresql://neondb_owner:mypassword@ep-dark-valley-123456.us-east-1.aws.neon.tech:5432/neondb
```

### 1.4. Migrar datos (opcional)

Si ya tienes datos en PostgreSQL local, puedes exportarlos e importarlos a Neon usando las herramientas de Neon o pg_dump/pg_restore.

---

## 2. Backend - Render

### 2.1. Crear cuenta

1. Ve a [render.com](https://render.com) y crea una cuenta
2. Conecta tu repositorio de GitHub

### 2.2. Crear servicio web

1. Haz clic en **New +** → **Web Service**
2. Conecta tu repositorio GitHub con el proyecto "alba"
3. Configura los siguientes parámetros:

| Parámetro | Valor |
|-----------|-------|
| **Name** | alba-backend |
| **Region** | La más cercana a ti |
| **Branch** | main (o tu rama principal) |
| **Root Directory** | (dejar vacío, raíz del repo) |
| **Language** | **Docker** |
| **Type** | Free |

**Importante:** Render detectará automáticamente el `Dockerfile` en la raíz del proyecto. No necesitas configurar Build Command ni Start Command, ya que todo está definido en el Dockerfile.

El Dockerfile usa una imagen multi-stage que:
1. Compila el proyecto con Gradle + JDK 21
2. Usa Eclipse Temurin JRE Alpine (muy ligera) para ejecutar la app
3. Incluye flags JVM optimizados para 512MB de RAM (`-Xmx256m -XX:+UseSerialGC`)

### 2.3. Variables de entorno

En la sección **Environment**, agrega estas variables:

| Variable | Valor | Descripción |
|----------|-------|-------------|
| `SPRING_PROFILES_ACTIVE` | `prod` | Activa el perfil de producción |
| `DB_URL` | `jdbc:postgresql://<host>:5432/<database>?sslmode=require` | URL JDBC de Neon (conexión directa, NO pooled) |
| `DB_USERNAME` | Tu usuario de Neon | Usuario de la base de datos |
| `DB_PASSWORD` | Tu contraseña de Neon | Contraseña de la base de datos |

**Importante para Neon:**
- Usa la conexión **directa** (sin `-pooler` en el host), no la conexión pooled. La conexión pooled usa PgBouncer en modo transaction, que no es compatible con Flyway.
- Asegúrate de incluir `?sslmode=require` al final de la URL.
- Ejemplo de URL correcta: `jdbc:postgresql://ep-dark-valley-123456.us-east-1.aws.neon.tech:5432/neondb?sslmode=require`

| `GOOGLE_CLIENT_ID` | Tu client ID | De Google Cloud Console |
| `GOOGLE_CLIENT_SECRET` | Tu client secret | De Google Cloud Console |
| `GOOGLE_REDIRECT_URI` | `https://alba-gflb.onrender.com/login/oauth2/code/google` | URL de callback OAuth |
| `ALBA_ENCRYPTION_KEY` | Tu clave de encriptación | Clave aleatoria (genera una con `openssl rand -hex 32`) |
| `GOOGLE_CALENDAR_CLIENT_ID` | Tu Calendar client ID | De Google Cloud Console |
| `GOOGLE_CALENDAR_CLIENT_SECRET` | Tu Calendar client secret | De Google Cloud Console |
| `GOOGLE_CALENDAR_REDIRECT_URI` | `https://alba-gflb.onrender.com/api/calendars/callback` | Callback de Calendar |
| `ALBA_ALLOWED_EMAILS` | (opcional) | Emails permitidos, separados por coma |

### 2.4. Configurar Google OAuth

1. Ve a [Google Cloud Console](https://console.cloud.google.com)
2. En tu proyecto, ve a **APIs y servicios** → **Credenciales**
3. Edita tu **Cliente de OAuth 2.0**
4. Agrega las **URIs de redirección autorizadas**:
   - `https://alba-gflb.onrender.com/login/oauth2/code/google`
   - `https://alba-gflb.onrender.com/api/calendars/callback`
5. Agrega las **Orígenes JavaScript autorizados**:
   - `https://alba.vercel.app` (el dominio de tu frontend en Vercel)

### 2.5. Desplegar

Haz clic en **Create Web Service**. Render ejecutará el build y desplegará la aplicación.

**Nota**: El primer inicio puede tardar varios minutos debido al build de Gradle.

---

## 3. Frontend - Vercel

### 3.1. Crear cuenta

1. Ve a [vercel.com](https://vercel.com) y crea una cuenta
2. Conecta tu cuenta de GitHub

### 3.2. Importar proyecto

1. Haz clic en **Add New...** → **Project**
2. Importa tu repositorio GitHub
3. Configura los siguientes parámetros:

| Parámetro | Valor |
|-----------|-------|
| **Framework Preset** | Vite |
| **Root Directory** | `web` |
| **Build Command** | `npm run build` |
| **Output Directory** | `dist` |

### 3.3. Configurar el dominio del backend

El archivo `web/vercel.json` ya contiene las reglas de rewrite que envían las peticiones `/api/*` y `/login/*` al backend. Por defecto, usa el dominio `alba-gflb.onrender.com`.

**Si cambias el nombre del servicio en Render**, actualiza el archivo `web/vercel.json` con el nuevo dominio:

```json
{
  "rewrites": [
    {
      "source": "/api/:match*",
      "destination": "https://TU-NOMBRE-SERVICIO.onrender.com/api/:match*"
    },
    {
      "source": "/login/:match*",
      "destination": "https://TU-NOMBRE-SERVICIO.onrender.com/login/:match*"
    }
  ]
}
```

No se requieren variables de entorno adicionales en Vercel.

### 3.4. Desplegar

Haz clic en **Deploy**. Vercel construirá y desplegará el frontend automáticamente.

---

## 4. Dominios y HTTPS

- **Render**: Asigna automáticamente un dominio como `alba-gflb.onrender.com` con HTTPS
- **Vercel**: Asigna automáticamente un dominio como `alba.vercel.app` con HTTPS
- Puedes configurar dominios personalizados gratuitos en ambos servicios

---

## 5. Consideraciones Importantes

### 5.1. Cold Starts en Render

El plan gratuito de Render apaga el servicio después de 15 minutos de inactividad. El primer request después de un cold start tarda ~30 segundos.

**Solución opcional**: Puedes usar un servicio como [UptimeRobot](https://uptimerobot.com) para hacer ping cada 5 minutos y mantener el servicio activo.

### 5.2. Memoria JVM

El comando de inicio incluye flags optimizados para 512MB de RAM:
- `-Xmx256m`: Memoria máxima del heap
- `-XX:+UseSerialGC`: Colector de basura simple (menos overhead)
- `-XX:+UseCompressedOops`: Reduce el uso de memoria para objetos

### 5.3. Neon Serverless

Neon serverless tiene un tiempo de conexión inicial más lento (~1-2 segundos) debido a su arquitectura serverless. La configuración de HikariCP en `application-prod.yml` está optimizada para esto.

### 5.4. Variables de entorno sensibles

**Nunca** commitees las variables de entorno al repositorio. Configúralas solo en los dashboards de Render y Vercel.

---

## 6. Verificación del Despliegue

### 6.1. Backend

1. Ve a `https://alba-gflb.onrender.com/actuator/health` (si tienes spring-boot-starter-actuator)
2. O verifica los logs en el dashboard de Render

### 6.2. Frontend

1. Ve a `https://alba.vercel.app`
2. Intenta iniciar sesión con Google
3. Verifica que las peticiones API se realizan correctamente

### 6.3. Base de datos

1. En el dashboard de Neon, verifica que las tablas se crearon correctamente
2. Flyway ejecuta las migraciones automáticamente al iniciar el backend

---

## 7. Comandos Útiles

### Build local para probar
```bash
# Backend
./gradlew :alba-app:bootJar
java -Xmx256m -jar alba-app/build/libs/alba-app-0.0.1-SNAPSHOT.jar

# Frontend
cd web
npm run build
npm run preview
```

### Conectar a Neon localmente
```bash
psql "host=<host> dbname=<database> user=<username> password=<password>"
```

---

## 8. Solución de Problemas

### Error de conexión a la base de datos
- Verifica que la URL JDBC sea correcta
- Asegúrate de que las credenciales de Neon sean correctas
- Revisa que la IP de Render no esté bloqueada en Neon (por defecto no lo está)

### Error 401 en OAuth
- Verifica que el `GOOGLE_REDIRECT_URI` coincida exactamente con lo configurado en Google Cloud Console
- Asegúrate de que el `GOOGLE_CLIENT_ID` y `GOOGLE_CLIENT_SECRET` sean correctos

### Cold start muy lento
- El primer build de Gradle en Render puede tardar 5-10 minutos
- Los reinicios posteriores son más rápidos porque Gradle usa cache

### Error de memoria (OOM)
- Si el backend se cae por falta de memoria, reduce `-Xmx256m` a `-Xmx192m`
- Verifica que no haya fugas de memoria en las conexiones a la base de datos

---

## Resumen de Costos

| Servicio | Plan | Costo |
|----------|------|-------|
| Neon | Free | $0/mes |
| Render | Free | $0/mes |
| Vercel | Hobby | $0/mes |
| **Total** | | **$0/mes** |
