# Búsqueda del Tesoro – Backend

Parte de la **Búsqueda del Tesoro – Minecraft**: página web donde los jugadores ingresan las palabras clave que encuentran explorando el mundo y reciben el mensaje con la siguiente pista.

API REST en Java 21 + Spring Boot 4.2 (Maven) con PostgreSQL (Neon). El frontend (Angular) vive en otro repositorio.

## Cómo funciona

1. El jugador ingresa su nombre de Minecraft. Se valida con la API de Mojang y se guarda con su
   **UUID** (no cambia aunque el jugador se cambie el nombre).
2. Las pistas tienen un **orden**. Una palabra clave solo es aceptada si corresponde a la
   *siguiente* pista del jugador: no se puede obtener la pista 2 sin haber desbloqueado la 1.
3. Al acertar, se registra el descubrimiento (jugador, pista, fecha) y se devuelve el mensaje.
4. La comparación ignora mayúsculas, tildes y espacios extra. Repetir una palabra ya resuelta
   vuelve a mostrar su mensaje sin error.
5. **Penalización**: cada palabra errada (o de una pista que aún no le toca) suma un error. Al
   llegar a 3 errores seguidos el jugador no puede enviar palabras durante 4 horas (responde 429).
   Los errores vuelven a cero al desbloquear una pista o al terminar la penalización. Ambos valores
   se cambian en `application.yaml` (`app.penalizacion.max-errores` y `app.penalizacion.duracion`).
6. Las palabras clave son **una sola palabra de letras** (con tildes y ñ). Lo que traiga números,
   espacios o símbolos se rechaza (400 `DATOS_INVALIDOS`) sin contar como error.
7. **Registro de intentos**: cada palabra enviada se guarda en la tabla `intento` con su resultado
   (`CORRECTA`, `REPETIDA`, `INCORRECTA`, `PENALIZADO`, `BLOQUEADO`, `COMPLETADA`) y su origen,
   para detectar a quien prueba palabras con varios nombres (ver *Revisar intentos*).

## Ejecutar

Requisitos: **JDK 21** (`JAVA_HOME` debe apuntar a él). No hace falta instalar Maven: se usa el wrapper.

1. Copia `.env.example` como `.env` y completa la conexión a la base de datos.
2. Ejecuta:

```powershell
.\mvnw.cmd spring-boot:run     # levanta en http://localhost:8080
.\mvnw.cmd test                # pruebas (usan H2 en memoria, no tocan Neon)
```

Al arrancar, **Flyway** crea o actualiza las tablas (`src/main/resources/db/migration`).
Para cambiar el esquema, agrega un archivo nuevo `V2__descripcion.sql`; nunca edites uno ya aplicado.

## Variables de entorno

En local se leen del archivo `.env` (no se sube a git). En el servidor, defínelas como variables de entorno reales.

| Variable | Uso |
|----------|-----|
| `DB_URL` | URL JDBC, p. ej. `jdbc:postgresql://<host>/neondb?sslmode=require&channelBinding=require` |
| `DB_USERNAME`, `DB_PASSWORD` | Credenciales de la base de datos |
| `TWITCH_CLIENT_ID`, `TWITCH_CLIENT_SECRET` | Credenciales de una app de Twitch (ver abajo). Opcional |
| `TWITCH_CHANNEL` | Canal de Twitch que se muestra en la página (p. ej. `linnaqt`) |
| `MINECRAFT_SERVER_HOST` | Servidor de Minecraft del evento, como se escribe en el juego (`play.ejemplo.com` o `play.ejemplo.com:25566`). Opcional |
| `MINECRAFT_SERVER_PORT` | Puerto del servidor. Si se omite, se usa el registro DNS SRV o el 25565 |
| `MINECRAFT_SERVER_NAME` | Nombre del servidor que se muestra en la página (Minecraft no lo envía) |
| `APP_CORS_ALLOWED_ORIGINS` | Orígenes permitidos (por defecto `http://localhost:4200`) |
| `APP_SEGUIMIENTO_SECRETO` | Secreto (texto aleatorio largo) para guardar la IP de cada intento como huella. Sin él, los intentos se guardan sin huella de IP. Si se cambia, las huellas nuevas dejan de coincidir con las viejas |
| `PORT` | Puerto HTTP (por defecto 8080) |

> Neon entrega la URL como `postgresql://usuario:clave@host/db?...`. Para JDBC antepone `jdbc:`,
> saca usuario y clave a `DB_USERNAME`/`DB_PASSWORD` y usa `channelBinding` en lugar de `channel_binding`.

## API

| Método y ruta | Descripción |
|---------------|-------------|
| `POST /api/jugadores` `{ "nombre": "Steve" }` | Valida el nombre con Mojang, registra al jugador y devuelve su progreso |
| `GET /api/jugadores/{uuid}/progreso` | Pistas desbloqueadas, total de pistas, si completó la búsqueda, `errores`, `maxErrores` y `penalizadoHasta` (fin de la penalización activa o `null`) |
| `POST /api/jugadores/{uuid}/palabras-clave` `{ "palabraClave": "..." }` | Intenta desbloquear la siguiente pista. Cabeceras opcionales para el registro: `X-Dispositivo` (ID del navegador) y `X-Jugador-Anterior` (UUID del jugador que usó antes ese navegador) |
| `GET /api/ranking?jugador={uuid}` | Top 10 de jugadores con más pistas desbloqueadas (a igual cantidad, primero quien llegó antes a su última pista). Con `jugador` (opcional), si ese jugador no está en el top se devuelve su puesto en `miPuesto` |
| `GET /api/penalizaciones` | Jugadores penalizados ahora (`penalizados`, con `penalizadoHasta`) y jugadores con al menos un error (`conErrores`), más la configuración (`maxErrores`, `duracionMinutos`) |
| `GET /api/servidor/estado` | Estado del servidor de Minecraft: en línea, jugadores conectados/máximo, versión, nombre, ícono y descripción (MOTD) con colores. Si quien responde es el proxy del hosting con el servidor apagado o dormido (protocolo -1, como hace exaroton), se informa fuera de línea. Se guarda 30 s en caché |
| `GET /api/twitch/estado` | Canal de Twitch: en vivo u offline, nombre, foto, título y juego (del stream en vivo o del último stream) y, en vivo, espectadores. Se guarda 60 s en caché |
| `GET /api/status` | Comprueba que la API responde |
| `GET /actuator/health` | Salud de la aplicación |

Los errores siguen el formato ProblemDetail (RFC 9457): `detail` trae el mensaje para el jugador y
`codigo` un valor estable: `NOMBRE_NO_EXISTE`, `JUGADOR_NO_REGISTRADO`, `PALABRA_INCORRECTA`,
`JUGADOR_PENALIZADO`, `BUSQUEDA_COMPLETADA`, `MINECRAFT_NO_DISPONIBLE`, `DATOS_INVALIDOS`, `CONFLICTO`.
`PALABRA_INCORRECTA` (422) incluye `errores` e `intentosRestantes`; `JUGADOR_PENALIZADO` (429)
incluye `penalizadoHasta`.

Las respuestas nunca incluyen las palabras clave.

## Credenciales de Twitch

1. Entra a https://dev.twitch.tv/console/apps (la cuenta de Twitch necesita la verificación en dos pasos activada).
2. *Register Your Application*: nombre libre, *OAuth Redirect URL* `http://localhost`, categoría *Website Integration*, tipo de cliente *Confidential*.
3. Copia el *Client ID* y genera un *Client Secret* (*New Secret*).
4. Ponlos en `.env` como `TWITCH_CLIENT_ID` y `TWITCH_CLIENT_SECRET`.

La app solo lee datos públicos (token de aplicación); nadie tiene que iniciar sesión con Twitch.

## Cargar las pistas

Este repositorio es público: **las palabras clave y mensajes reales no se escriben en el código**.
Se cargan directamente en la base de datos, por ejemplo desde el *SQL Editor* de Neon:

```sql
INSERT INTO pista (orden, palabra_clave, mensaje) VALUES
  (1, 'ejemplo', 'Mensaje que lleva a la pista 2'),
  (2, 'tesoro', 'Mensaje que lleva a la pista 3');
```

- `palabra_clave` debe ser **una sola palabra de letras**: la página no deja escribir números,
  espacios ni símbolos, así que una palabra con ellos sería imposible de desbloquear.

- `orden` define la secuencia (puede tener huecos: 1, 2, 5…).
- Al desbloquear la última pista, el jugador ve su mensaje como final de la búsqueda.

Consultar el progreso de los jugadores:

```sql
SELECT j.nombre, count(d.id) AS pistas, max(d.descubierto_en) AS ultima
FROM jugador j LEFT JOIN descubrimiento d ON d.jugador_id = j.id
GROUP BY j.nombre ORDER BY pistas DESC, ultima;
```

## Revisar intentos

Cada intento guarda, además de la palabra y el resultado:

- `dispositivo`: ID aleatorio que el navegador conserva aunque se cambie de jugador con "No soy yo".
- `nombre_anterior` / `jugador_anterior_id`: el jugador que usó ese navegador antes que el actual.
- `huella_ip`: HMAC de la IP. Dos intentos desde la misma red tienen la misma huella, pero la IP
  real no se guarda.

Son pistas para investigar, no pruebas: el navegador se puede borrar o usar en incógnito, y en una
misma casa varias personas comparten IP. Consultas útiles en el *SQL Editor* de Neon:

```sql
-- Navegadores usados por más de un jugador
SELECT dispositivo, string_agg(DISTINCT nombre_jugador, ', ') AS jugadores, count(*) AS intentos
FROM intento WHERE dispositivo IS NOT NULL
GROUP BY dispositivo HAVING count(DISTINCT jugador_id) > 1;

-- Redes (huella de IP) usadas por más de un jugador
SELECT huella_ip, string_agg(DISTINCT nombre_jugador, ', ') AS jugadores, count(*) AS intentos
FROM intento WHERE huella_ip IS NOT NULL
GROUP BY huella_ip HAVING count(DISTINCT jugador_id) > 1;

-- Cambios de nombre registrados
SELECT DISTINCT nombre_anterior, nombre_jugador FROM intento WHERE nombre_anterior IS NOT NULL;

-- Últimos intentos de un jugador
SELECT creado_en, palabra, resultado, pista_orden, nombre_anterior
FROM intento WHERE nombre_jugador = 'Steve' ORDER BY creado_en DESC LIMIT 50;
```

> Detrás de un proxy (Render, Vercel…) la IP que llega es la del proxy. Por eso `application.yaml` usa
> `server.forward-headers-strategy: framework`, que toma la IP del jugador de la cabecera `X-Forwarded-For`.
> Esa cabecera la puede inventar un cliente, así que la huella sirve como pista, no como prueba.

## Desplegar en Render

El repositorio trae un `Dockerfile` (Render no tiene Java nativo). En Render:

1. **New → Web Service**, conecta este repositorio. Runtime: **Docker**. Plan: Free.
2. **Health Check Path**: `/actuator/health`.
3. **Environment**: define las variables de la tabla de arriba (no hace falta `PORT`: Render la pone).
   Usa un `APP_SEGUIMIENTO_SECRETO` propio de producción, distinto al de tu `.env`.
   `APP_CORS_ALLOWED_ORIGINS` = `https://busqueda-tesoro-qt.vercel.app` (solo se usa si el navegador
   llama directo a Render; con el reenvío de Vercel no hace falta, pero no estorba).
4. Al arrancar, Flyway aplica las migraciones en Neon.

El `.dockerignore` deja fuera `.env`, así que la imagen nunca lleva credenciales.
En el plan gratis, Render apaga el servicio tras 15 min sin tráfico y tarda cerca de un minuto en despertar.

## Estructura de paquetes (`com.busqueda.backend`)

- `api` – controladores REST, DTOs y manejo de errores
- `servicio` – reglas de la búsqueda (secuencia de pistas, registro de jugadores)
- `dominio` – entidades JPA: `Pista`, `Jugador`, `Descubrimiento`
- `repositorio` – acceso a datos (Spring Data JPA)
- `minecraft` – cliente de la API de Mojang y consulta de estado del servidor (protocolo Server List Ping, no requiere ser administrador)
- `twitch` – cliente de la API Helix de Twitch
- `config` – configuración (CORS, propiedades `app.*`, reloj)
