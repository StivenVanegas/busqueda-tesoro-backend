# Búsqueda del Tesoro – Backend

Parte de la **Búsqueda del Tesoro – Minecraft**: página web donde los jugadores ingresan las palabras clave que encuentran explorando el mundo y reciben el mensaje con la siguiente pista.

API REST en Java 21 + Spring Boot 4.2 (Maven). El frontend (Angular) vive en otro repositorio.

Requisitos: **JDK 21** (`JAVA_HOME` debe apuntar a él).
No hace falta instalar Maven: se usa el wrapper `mvnw`.

```powershell
.\mvnw.cmd spring-boot:run     # levanta en http://localhost:8080
.\mvnw.cmd test                # ejecuta las pruebas
```

Endpoints iniciales:

| URL | Descripción |
|-----|-------------|
| `GET /api/status` | Comprueba que la API responde |
| `GET /actuator/health` | Salud de la aplicación |
| `/h2-console` | Consola de la base de datos (solo perfil `dev`) |

## Perfiles

- **dev** (por defecto): base de datos H2 en archivo `data/`, no requiere instalar nada.
- **prod**: PostgreSQL. Activar con `SPRING_PROFILES_ACTIVE=prod`.

## Variables de entorno

| Variable | Uso |
|----------|-----|
| `TWITCH_CLIENT_ID`, `TWITCH_CLIENT_SECRET` | Credenciales de la app en dev.twitch.tv |
| `MINECRAFT_SERVER_HOST`, `MINECRAFT_SERVER_PORT` | Servidor de Minecraft del evento |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | PostgreSQL (perfil `prod`) |
| `APP_CORS_ALLOWED_ORIGINS` | Orígenes permitidos (por defecto `http://localhost:4200`) |
| `PORT` | Puerto HTTP (por defecto 8080) |

Los secretos nunca se escriben en `application.yaml`; solo como variables de entorno.

## Estructura de paquetes (`com.busqueda.backend`)

- `api` – controladores REST
- `config` – configuración (CORS, propiedades `app.*`)
