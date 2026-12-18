# Sonido Vivo — Backend (microservicios Spring Boot)

Backend de la tienda online **Sonido Vivo** (DSY1104 Desarrollo FullStack II — Evaluación Parcial 3).
Lo consume el frontend React del repositorio `Fullstack-2` (carpeta `digital-audio-react`).

## Arquitectura

```
                       ┌──────────────────────┐
  React (localhost:3000)│  fetch + JWT Bearer  │
        │               └──────────────────────┘
        ├──► ms-usuarios  :8081  /api/v1/auth, /api/v1/usuarios   ──► MySQL db_usuarios
        ├──► ms-productos :8082  /api/v1/productos, /categorias    ──► MySQL db_productos
        └──► ms-pedidos   :8083  /api/v1/pedidos                   ──► MySQL db_pedidos
                                   │
                                   └──► ms-productos /api/v1/internal/stock/* (X-Internal-Key)
```

| Microservicio | Responsabilidad | Tablas |
|---|---|---|
| **ms-usuarios** | Login, registro, renovación y cierre de sesión (JWT), CRUD de usuarios y roles | `rol`, `usuario`, `refresh_token` |
| **ms-productos** | Catálogo, categorías, ofertas, stock y productos críticos | `categoria`, `producto` |
| **ms-pedidos** | Compra, historial del cliente, estados de envío, resumen de ventas | `boleta`, `detalle_boleta` |

Cada servicio es un proyecto Maven independiente, con su propio `application.properties` y su propia base de datos.

## Tecnologías

- Java 17 · Spring Boot 4.1.1 (Web MVC, Data JPA, Validation, Security)
- MySQL 8 (perfil `h2` para desarrollo sin instalar MySQL)
- JWT con `jjwt` 0.12 (access token de 15 min) + refresh token opaco de 7 días guardado como hash SHA-256; contraseñas con BCrypt
- Swagger / OpenAPI con `springdoc-openapi` 3.1.1
- Docker y docker-compose

## Cómo ejecutar

### Opción A — Docker (todo junto)

```bash
docker compose up --build
```

Levanta MySQL y los 3 microservicios. La primera vez se cargan los datos de prueba (51 productos, 3 usuarios, 5 pedidos).

### Opción B — Local con MySQL instalado

1. MySQL corriendo en `localhost:3306` (usuario `root`, clave `root`, o cambia `DB_USER` / `DB_PASSWORD`). Las bases se crean solas.
2. En tres terminales:

```bash
cd ms-usuarios  && ./mvnw spring-boot:run      # Windows: .\mvnw.cmd spring-boot:run
cd ms-productos && ./mvnw spring-boot:run
cd ms-pedidos   && ./mvnw spring-boot:run
```

### Opción C — Sin MySQL (base H2 en memoria)

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=h2
```

Consola H2: `http://localhost:808X/h2-console` (JDBC URL `jdbc:h2:mem:db_usuarios`, usuario `sa`, sin clave).

### Frontend

En `digital-audio-react` copia `.env.example` como `.env` (URLs de los 3 servicios) y ejecuta `npm start`.

## Swagger

| Servicio | URL |
|---|---|
| ms-usuarios | http://localhost:8081/swagger-ui.html |
| ms-productos | http://localhost:8082/swagger-ui.html |
| ms-pedidos | http://localhost:8083/swagger-ui.html |

Para probar rutas privadas: `POST /api/v1/auth/login` en ms-usuarios → copiar `accessToken` → botón **Authorize** en cualquier Swagger.

## Usuarios de prueba

| Rol | Correo | Clave |
|---|---|---|
| Administrador | admin@duoc.cl | admin1 |
| Vendedor | vendedor@duoc.cl | venta1 |
| Cliente | cliente@gmail.com | cliente1 |
| Cliente | camila.rojas@gmail.com | camila1 |
| Cliente | diego.munoz@duoc.cl | diego1 |
| Cliente | vale.perez@gmail.com | vale1 |

Todo pedido pertenece a un cliente registrado (columna `cliente_run`). Cada cliente ve **solo sus pedidos**: entra con dos clientes distintos y compara "Mi cuenta".

## Seguridad (JWT + roles)

1. `POST /api/v1/auth/login` valida la clave contra el hash **BCrypt** y responde `accessToken` (JWT, 15 min) y `refreshToken` (7 días).
2. Cada petición privada envía `Authorization: Bearer <accessToken>`.
3. `JwtAuthFilter` (en los 3 servicios) verifica firma, emisor, expiración y tipo de token, y carga el rol (`ROLE_ADMINISTRADOR`, `ROLE_VENDEDOR`, `ROLE_CLIENTE`).
4. Los permisos se revisan dos veces: reglas por URL en `SecurityConfig` y `@PreAuthorize` en cada endpoint.
5. **Refresh token seguro:** no es un JWT sino un valor aleatorio de 48 bytes. En la BD (tabla `refresh_token`) solo se guarda su **hash SHA-256**, así que aunque se filtre la base de datos los tokens no sirven.
   - Es **de un solo uso**: `POST /api/v1/auth/refresh` lo revoca y entrega un par nuevo (rotación).
   - Si alguien **reutiliza** un token ya usado (señal de robo), se revocan todas las sesiones de ese usuario.
   - `POST /api/v1/auth/logout` lo revoca al cerrar sesión.
   - Al desactivar a un usuario o cambiarle el rol se revocan sus tokens, así que su sesión se cierra.
6. Sin token → **401**; con token pero sin permiso → **403**. Todos los errores responden JSON con el mismo formato:

```json
{ "timestamp": "...", "status": 409, "error": "Conflict", "mensaje": "Stock insuficiente para ...", "ruta": "/api/v1/...", "errores": null }
```

| Acción | Administrador | Vendedor | Cliente | Sin sesión |
|---|:-:|:-:|:-:|:-:|
| Ver catálogo y categorías | ✔ | ✔ | ✔ | ✔ |
| Crear / editar / eliminar productos y categorías | ✔ | | | |
| Ver productos críticos | ✔ | ✔ | | |
| Actualizar stock | ✔ | | | |
| Comprar (crear pedido) | | | ✔ | |
| Ver sus propios pedidos | ✔ | ✔ | ✔ | |
| Ver todos los pedidos y su detalle | ✔ | ✔ | | |
| Cambiar estado de envío, anular pedidos, resumen de ventas | ✔ | | | |
| CRUD de usuarios, activar/desactivar, asignar roles | ✔ | | | |

El **Vendedor solo visualiza** productos y órdenes, tal como indica el Anexo 1 de la pauta
("todos los demás accesos no deben aparecer en la vista del vendedor"). Si intenta modificar algo llamando directo a la API, recibe **403**.

## Reglas de negocio principales

- **Stock sin sobreventa**: ms-pedidos llama a ms-productos (`/internal/stock/reservar`), que bloquea las filas (`SELECT ... FOR UPDATE`) y descuenta todo o nada. Si no alcanza, el pedido queda **Rechazada** con el motivo.
- **Precios desde el backend**: el navegador solo envía código y cantidad; el precio (con descuento) lo calcula ms-productos.
- **Estados de envío**: En preparación → Despachado → Entregado (no se retrocede). Solo pedidos pagados.
- **Anular pedido**: si estaba pagado y no entregado, las unidades vuelven al stock.
- **Usuarios**: RUN válido (módulo 11) y único, correo único y de dominio permitido, clave de 4 a 10 caracteres. Un administrador no puede desactivarse ni eliminarse a sí mismo y siempre queda al menos uno activo.
- **Categorías**: nombre único; no se elimina una categoría con productos.

## Pruebas

```bash
./mvnw test
```

Pruebas unitarias con JUnit 5 + Mockito (`RunUtilTest`, `UsuarioServiceTest`, `TokenServiceTest`, `ProductoServiceTest`, `PedidoServiceTest`).
La colección `postman/SonidoVivo.postman_collection.json` prueba el flujo completo (login → renovación → catálogo → compra → estado de envío → logout), incluidos los 401/403/409.

## Variables de entorno

| Variable | Uso | Por defecto |
|---|---|---|
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | Conexión MySQL | localhost / root / root |
| `JWT_SECRET` | Firma de los tokens (igual en los 3 servicios, mínimo 32 caracteres) | clave de desarrollo |
| `JWT_ACCESS_MINUTOS`, `JWT_REFRESH_DIAS` | Duración de los tokens (ms-usuarios) | 15 / 7 |
| `INTERNAL_KEY` | Clave de llamadas ms-pedidos → ms-productos | clave de desarrollo |
| `PRODUCTOS_URL` | URL de ms-productos (ms-pedidos) | http://localhost:8082 |
| `CORS_ORIGENES` | Origen del frontend | http://localhost:3000 |

En producción (AWS) cambia `JWT_SECRET`, `INTERNAL_KEY` y `DB_PASSWORD` y no los subas a GitHub (usa `.env`, ver `.env.example`).
