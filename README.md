# Viajeo — Backend

API REST para una agencia de viajes: **gestión de viajes** y **tareas automáticas**.
Proyecto SENA — Matias Agudelo Merchán y Emanuel Castaño Gómez.

Spring Boot 3.4.3 · Java 17 · MariaDB · JPA · Swagger · BCrypt.
Está escrito con el mismo estilo del ejemplo del instructor (`spring-encriptacion`).

## Qué cumple de la entrega

| Requisito del instructor | Dónde está |
|---|---|
| Backend con base de datos y JPA | `models/` (15 entidades = 15 tablas) y `repository/` (con `EntityManager`) |
| Swagger | http://localhost:8080/swagger-ui.html |
| Carpetas de capas organizadas | `models`, `repository`, `service`, `controller` |
| Cada modelo con sus capas | Los 15 modelos tienen su propio `Repository`, `Service` y `Controller` |
| Registro y login con contraseña encriptada | `UsuarioController` y `UsuarioService` (BCrypt con `PasswordEncoder`) |
| Mínimo 2 funcionalidades | (1) Gestión de viajes · (2) Tareas automáticas |

## Estructura

```
src/main/java/com/viajeo/
├── ViajeoApplication.java   Clase principal: carga el .env y arranca
├── SecurityConfig.java      Bean del PasswordEncoder (BCrypt)
├── models/                  15 entidades: una clase por tabla, con getters y setters
├── repository/              15 repositorios: consultas con EntityManager
├── service/                 15 services (uno por modelo) + 5 de lógica
└── controller/              15 controllers (uno por modelo)
```

Cómo se hizo cada cosa (igual que en el ejemplo del instructor):

- **Entidades:** `@Entity`, `@Table`, `@Id`, `@GeneratedValue`, `@Column`. Las relaciones se guardan
  como el id de la otra tabla (`idCliente`, `idViaje`...), igual que `idUsuario` en `Compra`.
- **Listas de valores** (estado, tipo, rol...): son `String`, como `rol` en `Usuario`.
  El service revisa que el valor sea uno de los permitidos.
- **Repositorios:** `persist` para crear, consultas nativas (`SELECT`, `DELETE`) y `merge` para actualizar.
- **Controllers:** `ResponseEntity<?>`. Reciben y devuelven la entidad. Si algo no existe responden
  `404`; si un dato está mal responden `400` con el mensaje en texto.
- **Login:** `LoginRequest` y `LoginResponse` son clases internas de `UsuarioController`.
  No hay token: el login responde id, email y rol.

Cada modelo tiene su `XxxRepository`, su `XxxService` y su `XxxController`
(por ejemplo `Abono` → `AbonoRepository` → `AbonoService` → `AbonoController` en `/api/abonos`).
Lo que pertenece a otra cosa lleva el id en el cuerpo: un abono lleva `idViaje`, un trayecto `idServicio`.

Además hay cinco clases en `service` que no son de ninguna tabla, porque son lógica y no datos:
`MotorTareasService`, `CalculoViajeService`, `ReglasViajeService`, `DatosInicialesService` y `Utilidades`.

Clases para explicar en la sustentación:

- `service/MotorTareasService` — una sola operación, `sincronizar`, que deja las tareas de un viaje
  como deben estar. No duplica tareas porque cada una tiene una clave única (`clave_origen`).
- `service/CalculoViajeService` — total, saldo, ganancia, fechas y estado mostrado se **calculan**,
  no se guardan (3FN).
- `service/ReglasViajeService` — qué le falta a un viaje para poder confirmarse.

## Cómo arrancar

1. En el `.env` (junto al `pom.xml`) van las tres líneas de la base de datos:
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

Al arrancar se crean las tablas (`ddl-auto=update`) y, si están vacías, se llenan las de apoyo:
6 reglas de tareas, 21 aeropuertos, 8 aerolíneas y 2 proveedores (`DatosInicialesService`).

## Recorrido para la demostración (en Swagger)

1. `POST /api/usuarios/registro` → crea el usuario; la respuesta no trae la contraseña.
   En la tabla `usuarios` la contraseña queda encriptada (`$2a$10$...`).
2. `POST /api/usuarios/login` → responde `id`, `email` y `rol`. Con otra contraseña responde 401.
3. `POST /api/clientes` y `POST /api/pasajeros`.
4. `POST /api/viajes` con `idCliente` e `idAsesor` → queda **COTIZADO**.
5. `POST /api/viaje-pasajeros` con `idViaje` e `idPasajero`.
6. `POST /api/viajes/{id}/confirmar` → responde 400 con la lista de lo que le falta.
7. `POST /api/servicios` con `idViaje` (VUELO, HOTEL, TRASLADO, SEGURO).
   Para el vuelo: `POST /api/trayectos` con `idServicio` (IDA, REGRESO) y
   `POST /api/segmentos` con `idTrayecto` (un segmento por cada avión).
8. `POST /api/viajes/{id}/confirmar` → responde las **8 tareas** creadas automáticamente.
9. `GET /api/viajes/{id}/resumen` → total, abonado, saldo y ganancia calculados.
10. `POST /api/abonos` con `idViaje` por todo el saldo → la tarea de cobro se completa sola
    (`GET /api/tareas/viaje/{idViaje}`).
11. `GET /api/tareas/tablero` → tareas vencidas, de hoy, próximas y saldos por cobrar.

El mismo recorrido está automatizado en `ApiTest`.

## Pruebas

```powershell
$env:JAVA_HOME="$env:USERPROFILE\.jdks\openjdk-17.0.2"; .\mvnw.cmd test
```

17 pruebas sobre H2 en memoria, así que no tocan la base real:

- `MotorTareasTest` — las 10 pruebas del motor de tareas, las reglas del viaje y los cálculos.
- `ApiTest` — registro y login con contraseña encriptada, el caso Cancún completo por la API y Swagger.

## Notas

- **Horas de los vuelos:** se escriben en la hora local de cada aeropuerto, como salen en el tiquete.
  Para calcular cuándo vence una tarea se convierten a hora de Colombia con la zona horaria del aeropuerto.
- **Sin permisos:** como no hay token, cualquier petición puede usar cualquier endpoint
  (igual que en el ejemplo del instructor). El rol es un dato del usuario; todavía no restringe nada.
- **Git:** control local con Conventional Commits. No se sube a GitHub.
