# Viajeo — Backend

API REST para una agencia de viajes: **gestión de viajes** y **tareas automáticas**.
Proyecto SENA — Matias Agudelo Merchán y Emanuel Castaño Gómez.

Stack: Spring Boot 3.4.3 · Java 17 · MariaDB · Spring Data JPA · Swagger (springdoc) · bcrypt + SHA-256 · JWT (jjwt).

## Qué cumple de la entrega

| Requisito del instructor | Dónde está |
|---|---|
| Backend con base de datos y JPA | `models/` (14 entidades, 15 tablas) y `repository/` (Spring Data JPA) |
| Swagger | http://localhost:8080/swagger-ui.html (botón **Authorize** para el token) |
| Carpetas de capas organizadas | `models`, `repository`, `service`, `controller` |
| Registro y login con contraseña encriptada | `AuthController`, `AuthService`, `ContrasenaService` (SHA-256 + bcrypt) |
| Mínimo 2 funcionalidades | (1) Gestión de viajes · (2) Tareas automáticas |

## Estructura

```
src/main/java/com/viajeo/
├── models/          Entidades JPA
│   └── enums/       Listas de valores (roles, estados, tipos...)
├── repository/      Interfaces JpaRepository
├── service/         Lógica de negocio (aquí están todas las reglas)
├── controller/      Endpoints REST: solo reciben, llaman al service y responden.
│                    Aquí también van los objetos de entrada y salida (`*Dto`) y el
│                    manejador global de errores (`GlobalExceptionHandler`)
├── ViajeoApplication.java
└── SecurityConfig, WebConfig, OpenApiConfig, AuthInterceptor, DatosIniciales...
                     Configuración suelta junto a la clase principal
```

Solo hay cuatro paquetes: `models`, `repository`, `service` y `controller`.
`application.properties` tiene únicamente la conexión, JPA y `JWT_SECRET`; todo lo demás sale del `.env`.

Clases clave para la sustentación:

- `service/MotorTareasService` — una sola operación, *sincronizar las tareas de un viaje*, que no duplica tareas (clave única `clave_origen`).
- `service/CalculoViajeService` — total, saldo, ganancia, fechas y estado mostrado se **calculan**, no se guardan (3FN).
- `service/ReglasViajeService` — qué le falta a un viaje para confirmarse y qué se revisa después de cada cambio.
- `AuthInterceptor` (suelto, junto a la clase principal) — exige el token en `/api/**` y revisa `@SoloAdmin`.

## Cómo arrancar

1. Copiar `.env.example` como `.env` y llenar la contraseña de MariaDB, `ADMIN_EMAIL` y `ADMIN_PASSWORD` (mínimo 8 caracteres).
   La base `viajeo` se crea sola (MariaDB de este equipo: puerto 3090).
2. Ejecutar:
   ```powershell
   $env:JAVA_HOME="$env:USERPROFILE\.jdks\openjdk-17.0.2"; .\mvnw.cmd spring-boot:run
   ```
3. Abrir Swagger: http://localhost:8080/swagger-ui.html

Al arrancar se crean las tablas y se cargan, si no existen: 6 reglas de tareas, aeropuertos,
aerolíneas, proveedores (Bestravel, Bedsonline) y el primer administrador del `.env`.

## Recorrido para la demostración (en Swagger)

1. `POST /api/auth/registro` → crea un ASESOR **inactivo**; la respuesta no trae la contraseña.
2. `POST /api/auth/login` con ese usuario → **403** cuenta pendiente.
3. `POST /api/auth/login` con el administrador → copiar el `token` y pegarlo en **Authorize**.
4. `PATCH /api/usuarios/{id}/activar` → ahora el asesor sí puede iniciar sesión.
5. `POST /api/clientes` (con su autorización de datos) y `POST /api/pasajeros`.
6. `POST /api/viajes` → queda **COTIZADO**.
7. `POST /api/viajes/{id}/servicios` (vuelo, hotel, traslado, seguro) y `POST /api/servicios/{id}/trayectos` (ida y regreso con sus segmentos).
8. `POST /api/viajes/{id}/confirmar` → responde las **8 tareas** creadas automáticamente.
9. `GET /api/viajes/{id}` → resumen calculado · `GET /api/viajes/{id}/tareas`.
10. `POST /api/viajes/{id}/abonos` por el saldo completo → la tarea de cobro se completa sola.

El mismo recorrido está automatizado en `CasoCancunApiTest`.

## Errores

Todos responden igual: `{ "codigo", "mensaje", "detalles", "fecha" }`.

| HTTP | Cuándo |
|---|---|
| 400 | Datos mal formados o faltantes (`detalles` lista cada campo) |
| 401 | Sin token, token vencido o credenciales inválidas |
| 403 | Sin permiso, o cuenta pendiente de activación |
| 404 | No existe |
| 409 | Duplicado (teléfono, email, documento) |
| 422 | Rompe una regla de negocio (paquete sin seguro, abono mayor que el saldo...) |

## Pruebas

```powershell
$env:JAVA_HOME="$env:USERPROFILE\.jdks\openjdk-17.0.2"; .\mvnw.cmd test
```

28 pruebas sobre H2 en memoria (modo MariaDB), así que no tocan la base real:

- `Bloque1Test` — tablas, datos iniciales y cifrado.
- `AuthFlujoTest` — registro, activación, login, token y roles.
- `MotorTareasTest` — las 10 pruebas obligatorias del motor y las reglas del viaje.
- `CasoCancunApiTest` — el caso Cancún completo por la API.

## Notas

- **Horas:** los vuelos se reciben y se muestran en la hora local de cada aeropuerto y se guardan en UTC.
  "Hoy" y las fechas de hoteles, traslados y tareas van en hora de Bogotá.
- **Enums:** MariaDB crea las columnas como `ENUM(...)` y `ddl-auto=update` **no** modifica columnas
  existentes. Si se agrega un valor a un enum hay que actualizar la columna a mano
  (`ALTER TABLE ... MODIFY ...`) o, en desarrollo, borrar la tabla para que JPA la cree de nuevo.
- **Git:** control local con Conventional Commits. No se sube a GitHub.
