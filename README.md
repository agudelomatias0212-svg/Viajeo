# Viajeo — Backend

API REST para la agencia de viajes: gestión de viajes y tareas automáticas.
Proyecto SENA — Matias Agudelo Merchán y Emanuel Castaño Gómez.

Stack: Spring Boot 3.4.3 · Java 17 · MariaDB · Spring Data JPA · Swagger (springdoc) · bcrypt + SHA-256 · JWT (jjwt).

## Estructura

```
src/main/java/com/viajeo/
├── models/          Entidades JPA (14 clases = 15 tablas con viaje_pasajero)
│   └── enums/       Listas de valores (roles, estados, tipos...)
├── repository/      Interfaces Spring Data JPA (JpaRepository)
├── service/         Lógica de negocio
├── controller/      Endpoints REST (desde el bloque 2)
└── config/          SecurityConfig (bcrypt) y DatosIniciales
```

## Cómo arrancar

1. Copiar `.env.example` como `.env` y llenar la contraseña de MariaDB, `ADMIN_EMAIL` y `ADMIN_PASSWORD`.
   La base `viajeo` se crea sola (MariaDB de este equipo: puerto 3090).
2. Ejecutar:
   ```powershell
   $env:JAVA_HOME="$env:USERPROFILE\.jdks\openjdk-17.0.2"; .\mvnw.cmd spring-boot:run
   ```
3. Swagger: http://localhost:8080/swagger-ui.html

Al arrancar se crean las tablas y se cargan, si no existen: 6 reglas de tareas, aeropuertos,
aerolíneas, proveedores (Bestravel, Bedsonline) y el primer administrador del `.env`.

## Pruebas

```powershell
$env:JAVA_HOME="$env:USERPROFILE\.jdks\openjdk-17.0.2"; .\mvnw.cmd test
```

Usan H2 en memoria (modo MariaDB), así que no tocan la base real.

## Nota sobre los enums

MariaDB crea las columnas enum como `ENUM(...)`. `ddl-auto=update` **no** modifica columnas
existentes: si se agrega un valor a un enum, hay que actualizar la columna a mano
(`ALTER TABLE ... MODIFY ...`) o, en desarrollo, borrar la tabla para que JPA la cree de nuevo.
