# Documento de APIs e Integración — Sonido Vivo

**Versión:** 1.0 · **Fecha:** 12/11/2026 · **Asignatura:** DSY1104 Desarrollo FullStack II — EV3

> Borrador base para el Anexo 2. Donde dice **[CAPTURA]** se debe pegar el pantallazo indicado
> (número, título, imagen con borde negro de 1 px y nota, como pide el formato del Anexo 4).

## 1. Descripción general

Sonido Vivo es una tienda de instrumentos de Viña del Mar que hoy vende por WhatsApp e Instagram,
con el stock en Excel. La solución es una tienda online React conectada a tres microservicios Spring Boot,
cada uno con su base de datos MySQL:

| Microservicio | Puerto | Responsabilidad | Base de datos |
|---|---|---|---|
| ms-usuarios | 8081 | Login, registro, JWT, usuarios y roles | db_usuarios (`rol`, `usuario`, `refresh_token`) |
| ms-productos | 8082 | Catálogo, categorías, ofertas, stock | db_productos (`categoria`, `producto`) |
| ms-pedidos | 8083 | Compras, estados de envío, resumen de ventas | db_pedidos (`boleta`, `detalle_boleta`) |

- URL base: `http://<servidor>:808X/api/v1` (rutas versionadas con `/v1`).
- Swagger: `http://<servidor>:808X/swagger-ui.html`.
- El detalle de cada endpoint está en el **Anexo 3 (Excel)**.

## 2. Modelo de datos

```
ROL (id PK, nombre UQ, descripcion)
USUARIO (id PK, run UQ, nombre, apellidos, correo UQ, clave_hash, telefono, fecha_nacimiento, region, comuna,
         direccion, activo, fecha_creacion, rol_id FK -> ROL)
REFRESH_TOKEN (id PK, token_hash UQ, usuario_id FK -> USUARIO, expira_en, revocado, creado_en)

CATEGORIA (id PK, nombre UQ)
PRODUCTO (id PK, codigo UQ, nombre, marca, precio, stock, stock_critico, descuento,
          descripcion, imagen, version, categoria_id FK -> CATEGORIA)

BOLETA (id PK, numero UQ, fecha, estado, estado_envio, medio_pago, motivo, tipo_entrega,
        cliente_run (NOT NULL, índice -> USUARIO.run), cliente_correo, cliente_nombre, cliente_apellidos,
        calle, departamento, region, comuna, indicaciones, total)
DETALLE_BOLETA (id PK, boleta_id FK -> BOLETA, producto_codigo, producto_nombre,
                precio_unitario, cantidad)
```

Decisiones de diseño (3FN):
- El rol es una tabla aparte (no un texto repetido en cada usuario).
- La categoría es una tabla aparte: al renombrarla los productos no se tocan.
- Se siguen los nombres del modelo propuesto en la pauta (USUARIO, BOLETA, DETALLE_BOLETA, PRODUCTO, CATEGORIA), más la tabla ROL.
- `DETALLE_BOLETA` guarda nombre y precio **al momento de la compra**, como una boleta: si mañana cambia el precio, el pedido histórico no cambia.
- **Relación USUARIO → BOLETA:** cada boleta pertenece a un cliente registrado mediante `cliente_run` (obligatorio). Se usa el RUN porque es único y no cambia (el correo sí puede editarse). Como los usuarios viven en otro microservicio no hay FK física entre bases: el RUN se toma siempre del token firmado al comprar, nunca del cuerpo de la petición.
- **Cada perfil ve solo sus pedidos:** `GET /pedidos/mios` filtra por el RUN del token y `GET /pedidos/{numero}` responde 403 si la boleta es de otro cliente. Administrador y Vendedor ven todas; en el detalle de un usuario el admin ve solo el historial de ese cliente (`GET /pedidos?run=`).
- `producto.version` (bloqueo optimista) y `SELECT ... FOR UPDATE` al descontar stock evitan que dos ventas usen la misma última unidad (problema 3.3 del caso).

## 3. Lógica de negocio

| Problema del caso | Cómo lo resuelve el backend |
|---|---|
| Catálogo desactualizado | `GET /productos` es público y se lee directo de MySQL |
| Venta de productos sin existencia / dos vendedores venden lo mismo | `ms-pedidos` → `ms-productos /internal/stock/reservar`: bloquea las filas y descuenta todo o nada; si no alcanza, el pedido queda **Rechazada** con el motivo |
| Stock se actualiza tarde | El stock se descuenta en la misma operación de la compra |
| Sin historial por cliente | `GET /pedidos/mios` (por RUN del token) y detalle de usuario en el panel con solo sus compras |
| El dueño no tiene resumen de ventas | `GET /pedidos/resumen?desde&hasta` y vista Reportes |
| Seguimiento del pedido | Estados En preparación → Despachado → Entregado (no se retrocede) |

## 4. Seguridad: autenticación con JWT y roles

1. El usuario envía correo y clave a `POST /api/v1/auth/login`.
2. ms-usuarios compara la clave con el hash **BCrypt** y, si es correcta y la cuenta está activa, responde:
   - `accessToken`: JWT de 15 min con `sub` (correo), `run`, `nombre`, `rol`, `tipo=access`.
   - `refreshToken`: valor aleatorio de 48 bytes (no es JWT), válido 7 días. En la BD solo se guarda su hash SHA-256.
3. El frontend envía `Authorization: Bearer <accessToken>` en cada petición privada.
4. Los tres servicios tienen el mismo `JwtAuthFilter`: valida firma HMAC (secreto compartido `JWT_SECRET`), emisor y expiración, y registra el rol como `ROLE_ADMINISTRADOR`, `ROLE_VENDEDOR` o `ROLE_CLIENTE`.
5. Doble control de permisos: reglas por URL en `SecurityConfig` y `@PreAuthorize` en cada endpoint.
6. **Renovación:** si el access token venció, el frontend llama `POST /auth/refresh`. El refresh token es de **un solo uso**: se revoca y se entrega un par nuevo (rotación). Si alguien reutiliza un token ya usado, se revocan todas las sesiones del usuario (detección de robo). Un usuario desactivado o con rol cambiado pierde sus sesiones.
   **Cierre de sesión:** `POST /auth/logout` revoca el refresh token en el servidor, así que ya no sirve aunque alguien lo haya copiado.
7. Respuestas: sin token o token inválido → **401**; rol sin permiso → **403**; siempre en JSON.
8. Llamadas entre servicios (`/api/v1/internal/**`) se protegen con el header `X-Internal-Key`, comparado en tiempo constante: un cliente no puede descontar stock llamando directo.
9. CORS solo acepta el origen del frontend; sesiones STATELESS (sin cookies → sin CSRF).

**[CAPTURA 1]** Swagger de ms-usuarios: login con respuesta 200 y los dos tokens.
**[CAPTURA 2]** Swagger: botón Authorize con el token y una ruta protegida respondiendo 200.
**[CAPTURA 3]** Petición sin token respondiendo 401 y con rol Cliente respondiendo 403.

## 5. Integración frontend ↔ backend

### 5.1 Flujo de datos

```
Componente React ──► servicio (productosService / ordenesService / usuariosService)
                       └► api.js: agrega Bearer, renueva token, fetch a /api/v1/...
                              └► microservicio ──► MySQL
       ◄── JSON ── cache.js (memoria) ── useDatos() redibuja la vista
```

- **Carga inicial** (`SincronizarDatos`): al abrir la app se piden catálogo y categorías (públicos). Según el rol: pedidos propios (Cliente), todos los pedidos (Vendedor), pedidos y usuarios (Administrador). Así cada rol descarga solo lo que puede ver.
- **Eficiencia:** los datos se piden una vez y se guardan en una caché en memoria; las vistas leen de ahí sin volver a llamar a la API. Después de crear/editar/eliminar se recarga solo la lista afectada.
- **Errores:** `api.js` transforma el JSON de error (`mensaje`, `errores` por campo) en mensajes que el formulario muestra junto a cada campo. Si el servidor no responde se muestra un aviso arriba de la página.

### 5.2 Ejemplo: compra

1. Checkout valida el formulario (despacho o retiro en tienda).
2. `POST /api/v1/pedidos` con `{ cliente, direccion, tipoEntrega, medioPago, items:[{codigo, cantidad}] }` — **sin precios**.
3. ms-pedidos llama a ms-productos: `cotizar` (precios oficiales con descuento) y `reservar` (descuenta stock).
4. Respuesta `201` con el pedido `Pagada` (estado de envío "En preparación") o `Rechazada` con motivo.
5. React vacía el carrito si fue pagada, navega a `/compra/exito/{numero}` o `/compra/error/{numero}` y recarga el catálogo para mostrar el stock nuevo.

**[CAPTURA 4]** Pestaña Network del navegador: `POST /pedidos` con el header Authorization y la respuesta 201.
**[CAPTURA 5]** Pantalla de compra exitosa y la tabla `boleta` / `detalle_boleta` en MySQL con el registro.
**[CAPTURA 6]** Compra rechazada por stock insuficiente (mensaje en pantalla).

## 6. Sesión en el frontend

- `sesion.js` guarda `{ accessToken, refreshToken, usuario }` en `localStorage` → la sesión sobrevive a recargar la página.
- Al recargar, `AuthContext` muestra "Verificando sesión..." en las rutas protegidas y valida el token con `GET /auth/me` (si venció, lo renueva). Si el backend responde 401/403, cierra la sesión.
- El rol mostrado siempre viene del backend: editar `localStorage` a mano no da permisos, porque cada petición se valida con la firma del token.
- Si la renovación falla o se cierra sesión en otra pestaña (evento `storage`), la sesión se cierra en todas.
- Al cerrar sesión se llama a `POST /auth/logout` (el backend revoca el refresh token) y se borran los tokens y los datos privados en memoria (pedidos y usuarios).
- La contraseña nunca se guarda en el navegador.

**[CAPTURA 7]** DevTools → Application → Local Storage con `da_sesion` (tokens), y la página recargada manteniendo la sesión.

## 7. Restricciones de acceso en el frontend

| Interfaz | Cliente | Vendedor | Administrador |
|---|:-:|:-:|:-:|
| Tienda, carrito | ✔ | ✔ | ✔ |
| Checkout, Mi cuenta | ✔ | | |
| Panel: Dashboard, Órdenes, Productos y sus detalles (solo ver), Perfil | | ✔ | ✔ |
| Actualizar stock, cambiar estado de envío | | | ✔ |
| Crear/editar/eliminar productos, Categorías, Usuarios, Reportes, Anular pedido | | | ✔ |

Según el Anexo 1, el **Vendedor solo visualiza** la lista y el detalle de productos y órdenes: en su vista no aparece ningún botón de modificación.

- **Rutas:** `RutaProtegida` redirige al login si no hay sesión (recordando la página pedida) o al inicio de su rol si no tiene permiso.
- **Menú:** `opcionesPorRol()` oculta Usuarios, Categorías y Reportes al Vendedor.
- **Botones:** `puede(usuario, 'accion')` (archivo `utils/permisos.js`) decide qué botones se dibujan.
- **Backend como respaldo:** aunque alguien fuerce la URL o la petición, el backend responde 403.

**[CAPTURA 8]** Panel del Vendedor (sin Usuarios/Categorías/Reportes y sin botones de stock, editar, eliminar ni selector de envío).
**[CAPTURA 9]** Panel del Administrador con todas las opciones.
**[CAPTURA 10]** Vendedor escribiendo `/admin/usuarios` en la barra → vuelve al dashboard.

## 8. Pruebas

| Tipo | Herramienta | Resultado |
|---|---|---|
| Unitarias backend (reglas de negocio) | JUnit 5 + Mockito (`./mvnw test`) | RUN, usuarios, stock, pedidos |
| API | Postman (`postman/SonidoVivo.postman_collection.json`, 43 peticiones con tests) | login, refresh de un solo uso, logout, CRUD, 401/403/409, compra, estados |
| Frontend | Jest + React Testing Library (backend falso con `fetch` simulado) | 222 pruebas, ~94 % de cobertura |
| Frontend | Jasmine + Karma (Chrome Headless) | 136 pruebas |

**[CAPTURA 11]** Postman Runner con todas las pruebas en verde.
**[CAPTURA 12]** Informe de cobertura de Jest.
