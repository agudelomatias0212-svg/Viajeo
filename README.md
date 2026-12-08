# Viajeo — Backend

API REST para una agencia de viajes. Tiene **login, registro y dos funcionalidades**:
gestión de viajes y tareas automáticas.
Proyecto SENA — Matias Agudelo Merchán y Emanuel Castaño Gómez.

Spring Boot 3.4.3 · Java 17 · MariaDB · JPA · Swagger · BCrypt.
Está escrito con el mismo estilo del ejemplo del instructor (`spring-encriptacion`).

## Qué cumple de la entrega

| Requisito del instructor | Dónde está |
|---|---|
| Backend con base de datos y JPA | `models/` (5 entidades = 5 tablas) y `repository/` (con `EntityManager`) |
| Swagger | http://localhost:8080/swagger-ui.html |
| Carpetas de capas organizadas | `models`, `repository`, `service`, `controller` |
| Registro y login con contraseña encriptada | `UsuarioController` y `UsuarioService` (BCrypt con `PasswordEncoder`) |
| Mínimo 2 funcionalidades | (1) Gestión de viajes · (2) Tareas automáticas |

## Estructura

```
src/main/java/com/viajeo/
├── ViajeoApplication.java   Clase principal: carga el .env y arranca
├── SecurityConfig.java      Bean del PasswordEncoder (BCrypt)
├── models/                  Usuario, Cliente, Viaje, Servicio, Tarea
├── repository/              Un repositorio por modelo (consultas con EntityManager)
├── service/                 Un service por modelo (validaciones y reglas)
└── controller/              Un controller por modelo (los endpoints)
```

Cada modelo tiene su `XxxRepository`, su `XxxService` y su `XxxController`:

| Tabla | Para qué | Endpoints |
|---|---|---|
| `usuarios` | Quien usa el sistema (asesor). Registro y login | `/api/usuarios` |
| `clientes` | A quién se le vende el viaje | `/api/clientes` |
| `viajes` | El viaje de un cliente, con su estado | `/api/viajes` |
| `servicios` | Lo que incluye el viaje: vuelo, hotel, traslado, seguro | `/api/servicios` |
| `tareas` | Pendientes que el sistema crea solo | `/api/tareas` |

Cómo se hizo cada cosa (igual que en el ejemplo del instructor):

- **Entidades:** `@Entity`, `@Table`, `@Id`, `@GeneratedValue`, `@Column`. Las relaciones se guardan
  como el id de la otra tabla (`idCliente`, `idViaje`...), igual que `idUsuario` en `Compra`.
- **Listas de valores** (estado, tipo, rol): son `String`, como `rol` en `Usuario`.
  El service revisa que el valor sea uno de los permitidos.
- **Repositorios:** `persist` para crear, consultas nativas (`SELECT`, `DELETE`) y `merge` para actualizar.
- **Services:** validan los datos. Si algo está mal lanzan `IllegalArgumentException` con el mensaje.
- **Controllers:** `ResponseEntity<?>`. Reciben y devuelven la entidad. Si algo no existe responden
  `404`; si un dato está mal responden `400` con el mensaje en texto (`try/catch`).
- **Login:** `LoginRequest` y `LoginResponse` son clases internas de `UsuarioController`.
  No hay token: el login responde id, email y rol.

## Las dos funcionalidades

### 1. Gestión de viajes (`ViajeService` y `ServicioService`)

- Un viaje pertenece a un cliente y lo atiende un asesor. Nace **COTIZADO**.
- Se le agregan servicios: `VUELO`, `HOTEL`, `TRASLADO`, `SEGURO` u `OTRO`, cada uno con lo que
  paga el cliente (`precioCliente`) y lo que le cuesta a la agencia (`costo`).
- `GET /api/viajes/{id}/resumen` calcula el **total, el costo y la ganancia** sumando los servicios.
  Esos valores no se guardan en la base de datos: se calculan cada vez.
- `POST /api/viajes/{id}/confirmar` pasa el viaje a **CONFIRMADO**, pero solo si está completo:
  debe tener al menos un servicio, y si es un `PAQUETE` debe incluir un seguro.
- `POST /api/viajes/{id}/cancelar` lo deja **CANCELADO** (no se borra) y ya no se puede modificar.

### 2. Tareas automáticas (`TareaService`)

Nadie escribe las tareas a mano. Cuando un viaje se confirma, el sistema crea una tarea por cada servicio:

| Servicio | Tarea que se crea | Cuándo vence |
|---|---|---|
| `VUELO` | Hacer check-in | 48 horas antes del vuelo |
| `HOTEL` | Confirmar hotel | 3 días antes del ingreso |
| `TRASLADO` | Confirmar traslado | 2 días antes |
| `SEGURO`, `OTRO` | Ninguna | — |

Todo lo hace un solo método, `TareaService.sincronizar(viaje)`, que se llama cada vez que cambia
el viaje o uno de sus servicios:

- Si el servicio no tiene tarea, la crea. Si ya la tiene, no la duplica.
- Si cambia la fecha del servicio, mueve el vencimiento de la tarea pendiente.
- Si se elimina el servicio o se cancela el viaje, la tarea pendiente queda **CANCELADA**.
- Una tarea **COMPLETADA** nunca se toca.

`POST /api/tareas/{id}/completar` marca la tarea como hecha y guarda quién la hizo y cuándo.

## Cómo arrancar

1. En el `.env` (junto al `pom.xml`) van las tres líneas de la base de datos. Ese archivo no está en el repositorio
   (tiene la contraseña), así que hay que crearlo:
   ```
   SPRING_DATASOURCE_URL=jdbc:mariadb://localhost:3090/viajeo?createDatabaseIfNotExist=true
   SPRING_DATASOURCE_USERNAME=root
   SPRING_DATASOURCE_PASSWORD=...
   ```
   Usar una base propia (`viajeo`), no la `crud` del ejemplo: allá ya existe una tabla `usuarios` distinta.
2. Ejecutar:
   ```powershell
   $env:JAVA_HOME="$env:USERPROFILE\.jdks\openjdk-17.0.2"; .\mvnw.cmd spring-boot:run
   ```
3. Abrir Swagger: http://localhost:8080/swagger-ui.html

Al arrancar se crean solas las 5 tablas (`ddl-auto=update`).

## Recorrido para la demostración (en Swagger)

1. `POST /api/usuarios/registro` → crea el usuario; la respuesta no trae la contraseña.
   En la tabla `usuarios` la contraseña queda encriptada (`$2a$10$...`).
   ```json
   { "nombres": "Laura", "apellidos": "Gomez", "email": "laura@viajeo.com", "contrasena": "clave12345" }
   ```
2. `POST /api/usuarios/login` → responde `id`, `email` y `rol`. Con otra contraseña responde 401.
   ```json
   { "email": "laura@viajeo.com", "contrasena": "clave12345" }
   ```
3. `POST /api/clientes`
   ```json
   { "nombres": "Ana", "apellidos": "Lopez", "telefono": "3115550001" }
   ```
4. `POST /api/viajes` → queda **COTIZADO**.
   ```json
   { "idCliente": 1, "idAsesor": 1, "tipoVenta": "PAQUETE", "destino": "Cartagena" }
   ```
5. `POST /api/servicios` (una vez por servicio: vuelo, hotel y traslado).
   ```json
   { "idViaje": 1, "tipo": "VUELO", "descripcion": "Avianca MDE-CTG", "fechaInicio": "2027-03-10T08:00:00", "precioCliente": 1200000, "costo": 1000000 }
   ```
6. `POST /api/viajes/1/confirmar` → responde **400**: a un paquete le falta el seguro.
7. `POST /api/servicios` con el seguro y `GET /api/viajes/1/resumen` → total, costo y ganancia.
   ```json
   { "idViaje": 1, "tipo": "SEGURO", "descripcion": "Asistencia medica", "precioCliente": 90000, "costo": 60000 }
   ```
8. `POST /api/viajes/1/confirmar` → responde las **3 tareas** que se crearon solas.
9. `GET /api/tareas/viaje/1` → las tareas con su fecha de vencimiento.
10. `POST /api/tareas/1/completar` con `{ "completadaPor": 1 }` → queda **COMPLETADA**.
11. `PUT /api/servicios/1` cambiando `fechaInicio` → la tarea de check-in cambia de fecha.
12. `POST /api/viajes/1/cancelar` → las tareas pendientes quedan **CANCELADAS**.

El mismo recorrido está automatizado en `ViajeoApiTests`.

## Pruebas

```powershell
$env:JAVA_HOME="$env:USERPROFILE\.jdks\openjdk-17.0.2"; .\mvnw.cmd test
```

16 pruebas sobre H2 en memoria, así que no tocan la base real:

- `ViajeoServiceTests` (13) — registro y login, reglas del viaje y las tareas automáticas.
- `ViajeoApiTests` (3) — registro y login por la API, el flujo completo de un viaje y Swagger.

## Frontend (solo en la rama `frontend`)

Pantallas en HTML, CSS y JavaScript puro, siguiendo el mockup de Figma. Están en
`src/main/resources/static` y las sirve el mismo Spring Boot: al arrancar el proyecto,
http://localhost:8080 abre el login. No se cambió ninguna clase de Java.

| Archivo | Pantalla |
|---|---|
| `index.html` | Login y crear cuenta |
| `inicio.html` | Tareas del día, próximas tareas y últimos viajes |
| `clientes.html`, `cliente.html` | Lista de clientes; registrar y editar |
| `viajes.html`, `viaje-nuevo.html` | Lista de viajes con filtros; crear viaje |
| `viaje.html` | Detalle: servicios, resumen, confirmar, cancelar y tareas |
| `tareas.html` | Tareas por pestañas (hoy, vencidas, próximas, completadas, canceladas) |
| `js/api.js` | Las llamadas a `/api/...` con `fetch` y la sesión |
| `css/estilos.css` | Estilos del mockup |

El login no usa token: guarda en el navegador el id, el email y el rol que responde
`/api/usuarios/login`. Ese id se envía como `idAsesor` o `completadaPor`.

## Notas

- **Sin permisos:** como no hay token, cualquier petición puede usar cualquier endpoint
  (igual que en el ejemplo del instructor). El rol es un dato del usuario; todavía no restringe nada.
- **Lo que quedó por fuera a propósito:** pasajeros, abonos, proveedores y el detalle de los vuelos.
  El proyecto se redujo a login, registro y dos funcionalidades para la entrega.
- **Git:** commits con Conventional Commits. El `.env` nunca se sube: está en el `.gitignore`.
