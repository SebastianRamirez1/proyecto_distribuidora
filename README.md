# Distribuidora de Huevos — Sistema de Gestión

Sistema de gestión integral para una distribuidora de huevos. Cubre ventas, inventario, clientes, créditos (fiado), abonos, caja diaria, **facturación de venta en PDF** conforme a la normativa colombiana DIAN y **migración digital** desde cuadernos físicos.

---

## Tabla de contenidos

1. [Características](#características)
2. [Stack tecnológico](#stack-tecnológico)
3. [Arquitectura](#arquitectura)
4. [Estructura del proyecto](#estructura-del-proyecto)
5. [Cómo levantar el proyecto](#cómo-levantar-el-proyecto)
6. [Despliegue](#despliegue)
7. [Autenticación](#autenticación)
8. [Referencia de la API](#referencia-de-la-api)
9. [Reglas de negocio](#reglas-de-negocio)
10. [Esquema de base de datos](#esquema-de-base-de-datos)
11. [Tests](#tests)
12. [Decisiones de diseño](#decisiones-de-diseño)

---

## Características

| Módulo | Descripción |
|--------|-------------|
| **Ventas** | Registro, historial y anulación de ventas; soporte para canasta entera y media canasta (EXTRA_MEDIA / AA_MEDIA); descuento por volumen automático |
| **Inventario** | Control de stock en tiempo real por tipo de huevo (EXTRA, AA, A, B); carga bulk; huevo dañado o repuesto por el proveedor; ajuste manual para correcciones |
| **Clientes** | Gestión de clientes normales y especiales con precios personalizados; notas internas; edición y eliminación |
| **Créditos (fiado)** | Control de saldo pendiente, historial de abonos, listado de deudores y estado de cuenta completo por cliente |
| **Migración digital** | Carga de saldo anterior desde cuadernos físicos sin crear ventas artificiales |
| **Caja diaria** | Reporte del día con totales por forma de pago |
| **Precios** | Precio público y precio de costo/liquidación actualizables; la media canasta se calcula automáticamente como tipo_base ÷ 2 |
| **Facturación** | Generación de facturas de venta en PDF con resolución DIAN, consecutivo automático y número único |
| **Dashboard** | Resumen del día: ventas, caja, stock e indicadores clave |
| **Seguridad** | Autenticación JWT stateless; todos los endpoints protegidos |

---

## Stack tecnológico

| Capa | Tecnología |
|------|------------|
| Backend | Java 21 · Spring Boot 3.3.5 · Spring Security + JWT (jjwt 0.12.6) |
| Persistencia | PostgreSQL 15 · Spring Data JPA · Hibernate |
| PDF | openhtmltopdf-pdfbox 1.0.10 (generación server-side) |
| Frontend | React 18 · Vite · Tailwind CSS |
| Build | Maven 3.9.6 · frontend-maven-plugin (Node 20 / npm) |
| Tests | JUnit 5 · Mockito · AssertJ (159 tests) |
| BD local | H2 en memoria (perfil default, sin necesidad de Docker) |
| Deploy | Docker Compose en un servidor propio, Oracle Cloud o Google Cloud gratis (Caddy · JRE 21 · PostgreSQL 17) |
| Empaquetado | JAR auto-contenido (SPA React embebido como recursos estáticos) |

---

## Arquitectura

El proyecto sigue **Clean Architecture / Domain-Driven Design** con tres capas bien separadas:

```
Dominio  <──  Aplicación  <──  Infraestructura
```

- **Dominio**: entidades con comportamiento real (no anémicas), value objects inmutables, interfaces de repositorio y excepciones de negocio. **No tiene ninguna importación de Spring.**
- **Aplicación**: un servicio por caso de uso. Orquesta el dominio. Solo depende del dominio.
- **Infraestructura**: implementaciones JPA de los repositorios, controladores REST, filtro JWT, generador PDF, configuración CORS/Security.

---

## Estructura del proyecto

```
proyecto_distribuidora/
├── frontend/                           ← SPA React (Vite + Tailwind)
│   └── src/
│       ├── api/                        ← Clientes Axios por módulo
│       ├── components/                 ← Layout, Sidebar, componentes UI
│       ├── context/AuthContext.jsx     ← Estado de autenticación global
│       └── pages/                      ← Dashboard · Ventas · Clientes · Inventario
│                                         Precios · Deudores · Reportes · Facturas
│
└── src/main/java/com/distribuidora/huevos/
    ├── domain/
    │   ├── entities/
    │   │   ├── Abono.java
    │   │   ├── Caja.java
    │   │   ├── Cliente.java
    │   │   ├── ConfiguracionFactura.java    ← Datos del emisor + resolución DIAN
    │   │   ├── Credito.java
    │   │   ├── Factura.java
    │   │   ├── Inventario.java              ← stock_extra/stock_aa en double (soporta 0.5)
    │   │   └── Venta.java
    │   ├── valueobjects/
    │   │   ├── Cantidad.java
    │   │   ├── DescuentoPorVolumen.java
    │   │   ├── Dinero.java
    │   │   ├── Precio.java
    │   │   ├── PrecioCosto.java             ← Precio de liquidación por tipo
    │   │   ├── PrecioEspecial.java
    │   │   └── PrecioPublico.java           ← obtenerPrecio() cubre EXTRA_MEDIA y AA_MEDIA
    │   ├── enums/
    │   │   ├── EstadoFactura.java           ← EMITIDA · ANULADA
    │   │   ├── TipoCliente.java             ← NORMAL · ESPECIAL
    │   │   ├── TipoFactura.java             ← MANUAL · ELECTRONICA
    │   │   ├── TipoPago.java                ← EFECTIVO · TRANSFERENCIA · FIADO
    │   │   └── TipoProducto.java            ← EXTRA · AA · A · B · EXTRA_MEDIA · AA_MEDIA
    │   ├── repositories/                    ← Interfaces puras (sin Spring)
    │   └── exceptions/                      ← Excepciones tipadas del negocio
    │
    ├── application/
    │   ├── service/                         ← Un servicio por caso de uso
    │   │   ├── RegistrarVentaService        ← Precio, stock y caja en una transacción
    │   │   ├── AnularVentaService           ← Revierte stock, caja y crédito
    │   │   ├── RegistrarAbonoService
    │   │   ├── CrearClienteService
    │   │   ├── ActualizarClienteService
    │   │   ├── EliminarClienteService
    │   │   ├── ActualizarPrecioClienteService
    │   │   ├── ActualizarPrecioPublicoService
    │   │   ├── ActualizarPrecioCostoService
    │   │   ├── CargarInventarioService
    │   │   ├── CargarInventarioBulkService  ← Los 4 tipos en una sola transacción
    │   │   ├── AjustarInventarioService     ← Corrección directa (conteo físico)
    │   │   ├── MermaService                 ← Huevo dañado o repuesto: mueve el stock y deja el motivo
    │   │   ├── CargarSaldoService           ← Migración digital desde cuadernos
    │   │   ├── ObtenerEstadoCuentaService   ← Historial unificado de cuenta por cliente
    │   │   ├── GenerarFacturaService        ← Crea factura con consecutivo atómico
    │   │   ├── ListarFacturasService
    │   │   ├── ObtenerConfiguracionFacturaService
    │   │   ├── ActualizarConfiguracionFacturaService
    │   │   ├── ConsultarDeudoresService
    │   │   ├── ConsultarHistorialAbonosService
    │   │   ├── ConsultarCreditoService
    │   │   ├── ConsultarVentasDiaService
    │   │   ├── ConsultarInventarioService
    │   │   ├── ConsultarPrecioPublicoService
    │   │   ├── ConsultarPrecioCostoService
    │   │   └── GenerarReporteCajaService
    │   ├── dto/command/                     ← Objetos de entrada (comandos)
    │   ├── dto/response/                    ← Objetos de salida
    │   └── mapper/                          ← Dominio ↔ DTO
    │
    └── infrastructure/
        ├── controller/                      ← REST Controllers + GlobalExceptionHandler
        ├── pdf/FacturaPdfGenerator.java     ← Genera PDF desde HTML con openhtmltopdf
        ├── persistence/
        │   ├── entity/                      ← Entidades JPA (@Entity)
        │   ├── repository/                  ← Spring Data JPA repositories
        │   └── impl/                        ← Implementaciones del dominio
        ├── security/                        ← JwtAuthFilter · JwtUtil · SecurityConfig
        └── config/                          ← CORS · ApplicationConfig
```

---

## Cómo levantar el proyecto

### Opción A — H2 en memoria (más rápido, sin Docker)

Perfil default: base de datos H2 en memoria. Los datos se pierden al reiniciar. Ideal para explorar el código o ejecutar tests.

```bash
mvn spring-boot:run
```

La app queda disponible en `http://localhost:8080`.

Si no defines `APP_PASSWORD`, al arrancar se genera una contraseña y se muestra en el log (`APP_PASSWORD no está definida. Valor generado…`). Usuario: `admin`.

Antes del primer commit, activa el escaneo de secretos local:

```bash
pip install pre-commit && pre-commit install
```

---

### Opción B — PostgreSQL real con Docker

#### 1. Levantar la base de datos

```bash
docker-compose up -d
```

PostgreSQL 15 queda disponible en `localhost:5432`:

| Parámetro | Valor |
|-----------|-------|
| Base de datos | `distribuidora_huevos` |
| Usuario | `postgres` |
| Contraseña | `postgres` |

El `schema.sql` se ejecuta automáticamente vía `docker-entrypoint-initdb.d`. Es **idempotente**: usa `CREATE TABLE IF NOT EXISTS`, `ALTER TABLE … ADD COLUMN IF NOT EXISTS` e `INSERT … WHERE NOT EXISTS`, por lo que es seguro correrlo sobre una BD ya existente con datos.

#### 2. Arrancar el backend

```bash
# Perfil postgres (sin SQL en consola)
mvn spring-boot:run -Dspring-boot.run.profiles=postgres

# Perfil local (con SQL visible en consola, útil en desarrollo)
mvn spring-boot:run -Dspring-boot.run.profiles=local
```

#### 3. JAR auto-contenido (backend + frontend juntos)

```bash
mvn package -P with-frontend
java -jar target/huevos-1.0.0-SNAPSHOT.jar
```

El perfil Maven `with-frontend` ejecuta `npm run build` dentro de `frontend/` y copia el `dist/` a `src/main/resources/static/`. El JAR resultante sirve la SPA en `/` y la API en `/api/`.

#### 4. Frontend en modo desarrollo (hot-reload)

```bash
cd frontend
npm install
npm run dev        # http://localhost:5173 — proxy automático al backend :8080
```

---

### Ejecutar los tests

```bash
mvn test
```

---

## Despliegue

Producción corre en un servidor propio (capa gratuita de Oracle Cloud o Google Cloud) con Docker Compose:

```
Internet ──443──► Caddy (HTTPS automático) ──► app Spring Boot + React ──► PostgreSQL
                  único puerto público          red interna de Docker      red interna, sin puertos
```

- Todo lo necesario está en [`deploy/`](deploy/): imagen de producción, `docker-compose.yml`,
  `Caddyfile` y scripts para preparar el servidor, generar la configuración, actualizar,
  hacer copias y restaurarlas.
- **Guía paso a paso:** [deploy/README.md](deploy/README.md).
- Secretos: solo en `deploy/.env` del servidor, generados con `deploy/generar-env.sh`.
  El perfil `prod` no arranca si falta alguno.
- Copias: diarias, cifradas con [age](https://github.com/FiloSottile/age) antes de tocar el
  disco y subidas fuera del servidor con rclone. La clave para abrirlas no vive en el servidor.

### Variables de entorno de `prod`

| Variable | Descripción |
|----------|-------------|
| `DB_URL` | URL JDBC de PostgreSQL (el compose la arma sola) |
| `DB_USERNAME` / `DB_PASSWORD` | Credenciales de la base |
| `APP_USERNAME` / `APP_PASSWORD` | Login de la aplicación. Obligatorias en `prod` |
| `JWT_SECRET` | 64+ caracteres aleatorios (`openssl rand -hex 64`). Obligatoria en `prod` |
| `APP_ALLOWED_ORIGIN` | Origen permitido por CORS (el compose usa `https://$DOMINIO`) |

### Flujo de ramas

Trunk-based: ramas cortas (horas o pocos días) que salen de `main` y vuelven a `main`.

```
feat/<nombre>  /  fix/<nombre>  /  chore/<nombre>  /  docs/<nombre>
        ↓  Pull Request (CI en verde)
        main
        ↓  deploy/actualizar.sh en el servidor
    producción
```

Nunca se hace commit directo a `main`. Todo entra por Pull Request.

---

## Autenticación

Todos los endpoints `/api/**` requieren un token JWT en el header:

```
Authorization: Bearer <token>
```

### Obtener token

```http
POST /api/auth/login
Content-Type: application/json

{
  "username": "admin",
  "password": "<APP_PASSWORD>"
}
```

Respuesta:
```json
{ "token": "eyJhbGciOiJIUzI1NiJ9..." }
```

El token es válido por **24 horas** (configurable con `app.jwt.expiration` en ms).

> Son públicos (sin token): `POST /api/auth/login`, `GET /api/health` y todos los recursos estáticos del frontend.

---

## Referencia de la API

### Autenticación

| Método | Endpoint | Auth | Descripción |
|--------|----------|------|-------------|
| POST | `/api/auth/login` | No | Obtener token JWT |

---

### Clientes

| Método | Endpoint | Descripción |
|--------|----------|-------------|
| GET | `/api/clientes` | Listar todos los clientes |
| POST | `/api/clientes` | Crear cliente (NORMAL o ESPECIAL) |
| PUT | `/api/clientes/{id}` | Editar datos del cliente (nombre, tipo, notas, precios) |
| PUT | `/api/clientes/{id}/precio-especial` | Actualizar solo el precio especial del cliente |
| DELETE | `/api/clientes/{id}` | Eliminar cliente (falla si tiene ventas o crédito activo) |
| POST | `/api/clientes/{id}/saldo-anterior` | Cargar saldo anterior desde cuaderno físico |
| GET | `/api/clientes/{id}/estado-cuenta` | Estado de cuenta completo (cargas + ventas fiado + abonos) |

**Crear cliente NORMAL:**
```json
POST /api/clientes
{
  "nombre": "Juan Pérez",
  "tipo": "NORMAL"
}
```

**Crear cliente ESPECIAL con precio especial y descuento por volumen:**
```json
POST /api/clientes
{
  "nombre": "Bodega López",
  "tipo": "ESPECIAL",
  "precioEspecialExtra": 16000.00,
  "precioEspecialAA":   14000.00,
  "precioEspecialA":    12000.00,
  "precioEspecialB":    10000.00,
  "descuentoDesdeCanastas": 5,
  "descuentoPrecioExtra": 15000.00,
  "descuentoPrecioAA":   13000.00,
  "descuentoPrecioA":    11000.00,
  "descuentoPrecioB":     9000.00,
  "notas": "Prefiere entrega los martes. Paga en 8 días."
}
```

Si `descuentoDesdeCanastas` es `null` o `0`, no hay descuento por volumen.

**Cargar saldo anterior (migración digital):**
```json
POST /api/clientes/1/saldo-anterior
{
  "monto": 340000.00,
  "descripcion": "Deuda del cuaderno al 01/05/2025"
}
```

Agrega el monto directamente al crédito del cliente sin crear una venta. Queda registrado en la tabla `carga_saldo` con fecha y descripción.

---

### Ventas

| Método | Endpoint | Descripción |
|--------|----------|-------------|
| GET | `/api/ventas/hoy` | Ventas del día actual |
| GET | `/api/ventas` | Historial completo de ventas |
| POST | `/api/ventas` | Registrar una venta |
| DELETE | `/api/ventas/{id}` | Anular venta (soft delete — devuelve stock y revierte caja) |

**Registrar venta:**
```json
POST /api/ventas
{
  "clienteId": 1,
  "tipoProducto": "EXTRA",
  "cantidad": 3,
  "tipoPago": "EFECTIVO"
}
```

`tipoProducto`: `EXTRA` · `AA` · `A` · `B` · `EXTRA_MEDIA` · `AA_MEDIA`

`tipoPago`: `EFECTIVO` · `TRANSFERENCIA` · `FIADO`

`clienteId` es **opcional**. Si se omite, la venta se registra al público general al precio público vigente. No se puede registrar fiado sin cliente.

`precioManual` (opcional): si se envía, sobreescribe el precio calculado para rebajas puntuales.

El precio unitario se calcula automáticamente:
- **Público general / cliente NORMAL** → precio público vigente
- **Cliente ESPECIAL** → precio especial del cliente
- **Descuento por volumen** → si la cantidad supera el umbral configurado
- **EXTRA_MEDIA / AA_MEDIA** → precio del tipo base ÷ 2

El stock se descuenta en la misma transacción. Para `EXTRA_MEDIA` y `AA_MEDIA` se descuentan **0.5 canastas** por unidad vendida.

**Anular venta:**
```
DELETE /api/ventas/{id}
```
Marca la venta como anulada (`anulada = true`), devuelve el stock al inventario, revierte el efecto en caja del día y, si era fiada, reduce la deuda del cliente. Todo en una sola transacción. Si necesitas corregir la cantidad de una venta, el flujo correcto es **anular + registrar nueva**.

---

### Abonos

| Método | Endpoint | Descripción |
|--------|----------|-------------|
| POST | `/api/ventas/abono` | Registrar abono a crédito de un cliente |

```json
POST /api/ventas/abono
{
  "clienteId": 1,
  "monto": 50000.00,
  "medioPago": "EFECTIVO"
}
```

`medioPago`: `EFECTIVO` · `TRANSFERENCIA`

---

### Créditos y deudores

| Método | Endpoint | Descripción |
|--------|----------|-------------|
| GET | `/api/creditos/deudores` | Clientes con saldo pendiente |
| GET | `/api/creditos/{clienteId}` | Crédito de un cliente específico |
| GET | `/api/creditos/{clienteId}/abonos` | Historial de abonos de un cliente |

---

### Inventario

| Método | Endpoint | Descripción |
|--------|----------|-------------|
| GET | `/api/inventario` | Stock actual por tipo |
| POST | `/api/inventario/cargar` | Sumar canastas de un tipo al stock |
| POST | `/api/inventario/cargar-bulk` | Sumar canastas de múltiples tipos en una sola transacción |
| PUT | `/api/inventario/ajustar` | Establecer el stock exacto (conteo físico, correcciones) |
| GET | `/api/mermas?fecha=` | Huevo dañado o repuesto de una jornada (sin fecha: la abierta) |
| POST | `/api/mermas?fecha=` | Anotar huevo dañado (sale del stock) o repuesto por el proveedor (entra) |
| DELETE | `/api/mermas/{id}` | Anular lo anotado y deshacer su efecto en el stock |

**Cargar un tipo:**
```json
POST /api/inventario/cargar
{
  "tipoProducto": "EXTRA",
  "cantidad": 100
}
```

**Cargar bulk:**
```json
POST /api/inventario/cargar-bulk
{
  "extra": 200,
  "aa":    150,
  "a":     100,
  "b":      50
}
```

**Ajustar stock (corrección directa):**
```json
PUT /api/inventario/ajustar
{
  "stockExtra": 87.5,
  "stockAA":    63.0,
  "stockA":     45,
  "stockB":     20
}
```

Reemplaza el stock actual con los valores exactos indicados. Acepta `0.5` para representar una canasta abierta (media canasta en existencia). No genera movimiento de caja ni venta.

**Anotar huevo dañado o repuesto:**
```json
POST /api/mermas
{
  "motivo": "ROTO",
  "tipoProducto": "EXTRA",
  "cantidad": 2,
  "nota": "Se cayó al descargar"
}
```

`motivo`: `ROTO`, `PODRIDO`, `CAMBIO_CLIENTE` (se le dio huevo bueno a cambio del malo) u `OTRO` sacan huevo del stock; `REPUESTO` (lo repuso el proveedor) lo suma, sin deuda nueva. `tipoProducto` admite `EXTRA_MEDIA` y `AA_MEDIA`. Con `ubicacionId` se mueve el stock de esa ubicación, en canastas enteras.

> **¿Cuándo usar ajustar, huevo dañado o anular?**
> Usa **ajustar** cuando la diferencia no fue una venta registrada (error de conteo, toma sin registro). Si el huevo se rompió, se pudrió o se cambió, anótalo como **huevo dañado**: queda el motivo y la hoja de liquidación explica la diferencia. Usa **anular venta** cuando sí hubo una venta registrada con cantidad incorrecta.

---

### Precios

| Método | Endpoint | Descripción |
|--------|----------|-------------|
| GET | `/api/precios/publico` | Precios públicos vigentes |
| PUT | `/api/precios/publico` | Actualizar precios públicos |
| GET | `/api/precios/costo` | Precios de costo/liquidación vigentes |
| PUT | `/api/precios/costo` | Actualizar precios de costo |

```json
PUT /api/precios/publico
{
  "precioExtra": 17000.00,
  "precioAA":    15000.00,
  "precioA":     13000.00,
  "precioB":     11000.00
}
```

```json
PUT /api/precios/costo
{
  "costoExtra": 14000.00,
  "costoAA":    12500.00,
  "costoA":     11000.00,
  "costoB":      9500.00
}
```

Los precios de `EXTRA_MEDIA` y `AA_MEDIA` se calculan automáticamente como `tipo_base ÷ 2` — no se configuran por separado.

---

### Facturación

| Método | Endpoint | Descripción |
|--------|----------|-------------|
| GET | `/api/facturas` | Listar todas las facturas emitidas |
| POST | `/api/facturas/generar` | Generar factura para una venta |
| GET | `/api/facturas/{id}/pdf` | Descargar PDF de una factura |
| GET | `/api/facturas/configuracion` | Obtener configuración del emisor |
| PUT | `/api/facturas/configuracion` | Actualizar configuración del emisor |

**Generar factura:**
```json
POST /api/facturas/generar
{
  "ventaId": 1,
  "nitCliente": "900123456-1",
  "tipo": "MANUAL"
}
```

`tipo`: `MANUAL` · `ELECTRONICA`
`nitCliente`: opcional. Si se omite, queda como `"Sin NIT"`.

Cada venta puede tener **una sola** factura. Intentar facturar una venta ya facturada retorna `400`. No se pueden facturar ventas anuladas.

**Configurar datos del emisor:**
```json
PUT /api/facturas/configuracion
{
  "razonSocial":       "La Golondrina Distribuidora de Huevos",
  "nit":               "900.123.456-1",
  "direccion":         "Calle 10 # 5-23",
  "ciudad":            "Medellín",
  "telefono":          "3001234567",
  "regimen":           "No responsable de IVA",
  "resolucionNumero":  "18764000001",
  "resolucionFecha":   "2024-01-15",
  "resolucionPrefijo": "FAC",
  "resolucionDesde":   1,
  "resolucionHasta":   9999
}
```

La configuración es una **fila única** (singleton). El consecutivo (`FAC00001`, `FAC00002`, …) se incrementa con **bloqueo pesimista de escritura** para evitar duplicados en concurrencia.

**Descargar PDF:**
```
GET /api/facturas/{id}/pdf
```

Responde con `Content-Type: application/pdf` y `Content-Disposition: attachment; filename="factura-FAC00001.pdf"`.

> Los huevos están **excluidos de IVA** según el Art. 424 del Estatuto Tributario colombiano (bienes de la canasta familiar). El PDF lo declara explícitamente.

---

### Reportes de caja

| Método | Endpoint | Descripción |
|--------|----------|-------------|
| GET | `/api/reportes/caja/hoy` | Reporte de caja del día actual |
| GET | `/api/reportes/caja?fecha=YYYY-MM-DD` | Reporte de caja de una fecha específica |

---

### Healthcheck

| Método | Endpoint | Descripción |
|--------|----------|-------------|
| GET | `/api/health` | Retorna `200 OK` — usado por el healthcheck de Docker |

---

## Reglas de negocio

| # | Regla |
|---|-------|
| 1 | **Cliente NORMAL** → paga precio público vigente |
| 2 | **Cliente ESPECIAL** → paga su precio especial personalizado por tipo de huevo |
| 3 | **Descuento por volumen** → si el cliente ESPECIAL tiene descuento configurado y compra ≥ N canastas, se aplica automáticamente |
| 4 | **Sin descuento configurado** → cliente ESPECIAL paga su precio especial base siempre |
| 5 | **Público general** → sin cliente seleccionado; paga precio público; no puede ser fiado |
| 6 | **Media canasta (EXTRA_MEDIA / AA_MEDIA)** → precio = tipo_base ÷ 2; descuenta 0.5 canastas del stock por unidad; anular restaura 0.5 por unidad |
| 7 | **Stock en tiempo real** → no se puede vender más del stock disponible; se descuenta al registrar en la misma transacción |
| 8 | **Venta inmutable** → precio calculado en el constructor; campos `final`; sin setters |
| 9 | **Anulación de venta** → soft delete (`anulada = true`); devuelve stock, revierte caja y crédito en la misma transacción |
| 10 | **Corrección de cantidad** → anular la venta incorrecta + registrar una nueva con la cantidad correcta |
| 11 | **Fiado** → genera o incrementa el crédito del cliente; queda como deuda pendiente |
| 12 | **Abono** → reduce el saldo pendiente; no puede exceder la deuda actual |
| 13 | **Carga de saldo anterior** → registra deudas previas al sistema sin crear ventas artificiales; queda en tabla `carga_saldo` con descripción y fecha |
| 14 | **Caja diaria** → una fila por día; acumula efectivo, transferencias, fiados y abonos por separado para evitar doble conteo |
| 15 | **Precios con `BigDecimal`** → escala 2 en todo el sistema; nunca `double` ni `float` para dinero |
| 16 | **Una factura por venta** → el sistema valida unicidad; no se puede facturar la misma venta dos veces |
| 17 | **No facturar ventas anuladas** → validación explícita antes de generar la factura |
| 18 | **Consecutivo de factura sin duplicados** → `@Lock(PESSIMISTIC_WRITE)` garantiza atomicidad bajo concurrencia |
| 19 | **Huevos excluidos de IVA** → Art. 424 E.T. (canasta familiar); el PDF lo declara explícitamente |

---

## Esquema de base de datos

```sql
-- Clientes
clientes (
    id, nombre, tipo,
    precio_especial_extra, precio_especial_aa, precio_especial_a, precio_especial_b,
    descuento_desde_canastas,
    descuento_precio_extra, descuento_precio_aa, descuento_precio_a, descuento_precio_b,
    notas TEXT                              -- notas internas opcionales
)

-- Ventas con soft delete
ventas (
    id, cliente_id → clientes (nullable = público general),
    tipo_producto, cantidad,
    precio_unitario, costo_unitario,        -- costo_unitario para liquidación
    tipo_pago, fecha,
    anulada BOOLEAN DEFAULT FALSE, fecha_anulacion
)

-- Inventario (fila única / singleton)
-- stock_extra y stock_aa son DOUBLE PRECISION para soportar 0.5 (media canasta abierta)
inventario (
    id,
    stock_extra DOUBLE PRECISION,           -- ej: 79.5 = 79 canastas + 1 abierta
    stock_aa    DOUBLE PRECISION,
    stock_a     INTEGER,
    stock_b     INTEGER
)

-- Caja diaria
caja (
    id, fecha UNIQUE,
    total_efectivo, total_transferencia, total_fiado, total_abonos
)

-- Créditos (uno por cliente)
creditos (id, cliente_id UNIQUE → clientes, monto_total, monto_pagado)

-- Abonos
abonos (id, cliente_id → clientes, monto, medio_pago, fecha)

-- Carga de saldo anterior (migración digital desde cuadernos)
carga_saldo (id, cliente_id → clientes, monto, descripcion, fecha)

-- Precio público (fila única / singleton)
precio_publico (id, precio_extra, precio_aa, precio_a, precio_b)

-- Precio de costo/liquidación (fila única / singleton)
precio_costo (id, costo_extra, costo_aa, costo_a, costo_b)

-- Configuración de factura (fila única / singleton)
configuracion_factura (
    id, razon_social, nit, direccion, ciudad, telefono, regimen,
    resolucion_numero, resolucion_fecha, resolucion_prefijo,
    resolucion_desde, resolucion_hasta, consecutivo_actual
)

-- Facturas emitidas
facturas (
    id, numero UNIQUE,
    venta_id → ventas (nullable), cliente_id → clientes (nullable),
    fecha_emision, tipo, estado,
    nombre_cliente, nit_cliente,
    tipo_producto, cantidad, precio_unitario, total, tipo_pago
)
```

El `schema.sql` es **idempotente**: usa `CREATE TABLE IF NOT EXISTS`, `ALTER TABLE … ADD COLUMN IF NOT EXISTS` e `INSERT … WHERE NOT EXISTS`. Actúa también como sistema de migración incremental: contiene todos los `ALTER TABLE`, `UPDATE` y correcciones de versiones anteriores. Se puede ejecutar sobre una base de datos existente con datos sin riesgo.

---

## Tests

La suite cubre el dominio puro y los casos de uso con Mockito. Al no tener el dominio dependencias de Spring, los tests son rápidos y no necesitan contexto de aplicación.

| Suite | Tests | Qué cubre |
|-------|-------|-----------|
| `RegistrarVentaServiceTest` | 13 | Flujos normales, media canasta, público general, precio manual, precio cero, fiado |
| `AnularVentaServiceTest` | 11 | Efectivo, fiado, público general, media canasta EXTRA/AA, error paths |
| `AjustarInventarioServiceTest` | 5 | Valores exactos, decimales (0.5/7.5), negativo, reset a cero, respuesta DTO |
| `RegistrarAbonoServiceTest` | 6 | Abono normal, exceso, cliente inexistente |
| `EliminarClienteServiceTest` | 5 | Eliminar, cliente con ventas, cliente con crédito |
| `GenerarFacturaServiceTest` | 11 | Generar, duplicado, venta anulada, consecutivo |
| `CargarSaldoServiceTest` | 5 | Carga de saldo, cliente inexistente, monto negativo |
| `CajaTest` | 18 | Registrar pagos, revertir, totales |
| `CreditoTest` | 14 | Agregar deuda, abonar, revertir, saldo pendiente |
| `InventarioTest` | 15 | Stock entero y media canasta (EXTRA_MEDIA/AA_MEDIA), independencia por tipo, overflow |
| `ClienteTest` | 9 | Precios especiales, descuento por volumen, validaciones |
| `VentaTest` | 4 | Total, ganancia, anulación |
| `ConfiguracionFacturaTest` | 8 | Consecutivo, avanzar, validaciones |
| `PrecioPublicoTest` | 8 | Todos los tipos + EXTRA_MEDIA/AA_MEDIA, invariante 2×media = entera |
| `DineroTest` | 15 | Operaciones aritméticas, escala |
| `PrecioTest` | 6 | Validaciones, multiplicar, dividir |
| `CantidadTest` | 6 | Validaciones, comparaciones |
| **Total** | **159** | |

```bash
mvn test
```

---

## Decisiones de diseño

### Arquitectura limpia
El dominio no tiene ninguna importación de Spring. Los repositorios del dominio son interfaces puras; las implementaciones JPA viven en infraestructura. Esto permite testear el dominio sin Spring y cambiar el ORM o la BD sin tocar la lógica de negocio.

### `schema.sql` como sistema de migración
En lugar de Flyway o Liquibase se usa un único `schema.sql` idempotente. Cada nueva tabla o columna se agrega con `IF NOT EXISTS`. El archivo también contiene las migraciones de datos históricas. Es más simple de mantener para un proyecto de una sola instancia.

### `Inventario`, `PrecioPublico`, `PrecioCosto` y `ConfiguracionFactura` como singleton
Son filas únicas inicializadas en `schema.sql`. El servicio siempre las lee/actualiza; nunca las crea desde la API. Esto simplifica la API (sin IDs ni paginación) y evita estados inconsistentes.

### `stock_extra` y `stock_aa` como `DOUBLE PRECISION`
Para soportar medias canastas (0.5) se usa `double` en Java y `DOUBLE PRECISION` en PostgreSQL. El tipo `DOUBLE PRECISION` puede representar 0.5 exactamente (es 2⁻¹, fracción binaria exacta), a diferencia de valores como 0.1 que sí tienen error de representación. No se usa `NUMERIC` porque Hibernate mapea `Double` a `float(53)`, lo que causaría fallo en la validación de esquema al arrancar.

### `Venta` inmutable
Los campos de precio, cantidad y tipo son `final`. El precio se calcula en el constructor del servicio según las reglas del cliente. Esto hace que el historial sea auditable: el precio queda fijado en el momento exacto de la venta.

### Corrección de ventas por anulación + nueva venta
No existe un endpoint de "editar venta". Para corregir la cantidad o el precio de una venta registrada, el flujo es anular la venta incorrecta y registrar una nueva con los valores correctos. Esto mantiene un audit trail claro: la venta anulada queda en el historial con su fecha de anulación.

### Anulación con reversión atómica
`AnularVentaService` revierte stock, caja y crédito en la misma transacción `@Transactional`. Si algo falla, ningún efecto parcial queda persistido.

### Migración digital desde cuadernos físicos
`CargarSaldoService` permite registrar deudas previas al sistema sin crear ventas artificiales. Queda en una tabla separada `carga_saldo` para diferenciarlo de las ventas normales. El estado de cuenta del cliente (`/estado-cuenta`) unifica ambos orígenes en una sola vista cronológica.

### `Caja.totalAbonos` separado de `totalEfectivo`
Los abonos no se suman a `totalEfectivo` para evitar doble conteo: un crédito (fiado) ya incrementó `totalFiado` al hacer la venta, y el abono solo reduce la deuda. `calcularTotalCobrado()` los trata por separado.

### Consecutivo de factura con lock pesimista
`GenerarFacturaService` llama a `configRepo.findUnicaParaActualizar()` con `@Lock(PESSIMISTIC_WRITE)`. Esto serializa la generación de facturas y garantiza que dos requests concurrentes no produzcan el mismo número de consecutivo.

### Frontend integrado en el JAR
El perfil Maven `with-frontend` compila React y copia el `dist/` a `src/main/resources/static/`. `SpaController` reenvía cualquier ruta no-API a `index.html`. No se necesita Nginx ni servidor de archivos separado: un solo proceso, un solo JAR.

### JWT stateless
No hay sesiones del lado del servidor. Cada request lleva el token en `Authorization: Bearer`. `JwtAuthFilter` valida la firma y carga el usuario en el `SecurityContext` antes de cada request.

### Generación de PDF server-side
`FacturaPdfGenerator` convierte un template HTML a PDF con `openhtmltopdf-pdfbox`. El template usa exclusivamente CSS 2.1 (layout con `<table>`, no flexbox) para compatibilidad total con el motor de layout de la librería. Sin fuentes del sistema: PDFBox usa sus fuentes PDF estándar integradas (Helvetica), lo que funciona correctamente en entornos headless como un contenedor Docker.

### Scroll deshabilitado en inputs numéricos
Un listener global en `main.jsx` hace `.blur()` sobre cualquier `input[type=number]` cuando el usuario hace scroll encima de él. Los botones ▲▼ siguen funcionando con click. Se aplica a todos los módulos sin tocar cada componente individualmente.
