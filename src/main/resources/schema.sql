-- =====================================================
-- Tablas principales (idempotentes con IF NOT EXISTS)
-- =====================================================

CREATE TABLE IF NOT EXISTS clientes (
    id                       BIGSERIAL PRIMARY KEY,
    nombre                   VARCHAR(100)   NOT NULL,
    tipo                     VARCHAR(20)    NOT NULL,
    -- Precios especiales por tipo de huevo
    precio_especial_extra    DECIMAL(12, 2),
    precio_especial_aa       DECIMAL(12, 2),
    precio_especial_a        DECIMAL(12, 2),
    precio_especial_b        DECIMAL(12, 2),
    -- Descuento por volumen
    descuento_desde_canastas INTEGER,
    descuento_precio_extra   DECIMAL(12, 2),
    descuento_precio_aa      DECIMAL(12, 2),
    descuento_precio_a       DECIMAL(12, 2),
    descuento_precio_b       DECIMAL(12, 2)
);

CREATE TABLE IF NOT EXISTS ventas (
    id              BIGSERIAL PRIMARY KEY,
    cliente_id      BIGINT         NOT NULL REFERENCES clientes (id),
    tipo_producto   VARCHAR(20)    NOT NULL,
    cantidad        INTEGER        NOT NULL,
    precio_unitario DECIMAL(12, 2) NOT NULL,
    tipo_pago       VARCHAR(20)    NOT NULL,
    fecha           TIMESTAMP      NOT NULL
);

CREATE TABLE IF NOT EXISTS inventario (
    id          BIGSERIAL PRIMARY KEY,
    stock_extra INTEGER NOT NULL DEFAULT 0,
    stock_aa    INTEGER NOT NULL DEFAULT 0,
    stock_a     INTEGER NOT NULL DEFAULT 0,
    stock_b     INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS caja (
    id                   BIGSERIAL PRIMARY KEY,
    fecha                DATE           NOT NULL UNIQUE,
    total_efectivo       DECIMAL(12, 2) NOT NULL DEFAULT 0,
    total_transferencia  DECIMAL(12, 2) NOT NULL DEFAULT 0,
    total_fiado          DECIMAL(12, 2) NOT NULL DEFAULT 0,
    total_abonos         DECIMAL(12, 2) NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS creditos (
    id           BIGSERIAL PRIMARY KEY,
    cliente_id   BIGINT         NOT NULL UNIQUE REFERENCES clientes (id),
    monto_total  DECIMAL(12, 2) NOT NULL DEFAULT 0,
    monto_pagado DECIMAL(12, 2) NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS abonos (
    id          BIGSERIAL PRIMARY KEY,
    cliente_id  BIGINT         NOT NULL REFERENCES clientes (id),
    monto       DECIMAL(12, 2) NOT NULL,
    medio_pago  VARCHAR(20)    NOT NULL,
    fecha       TIMESTAMP      NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS precio_publico (
    id           BIGSERIAL PRIMARY KEY,
    precio_extra DECIMAL(12, 2) NOT NULL DEFAULT 0,
    precio_aa    DECIMAL(12, 2) NOT NULL DEFAULT 0,
    precio_a     DECIMAL(12, 2) NOT NULL DEFAULT 0,
    precio_b     DECIMAL(12, 2) NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS precio_costo (
    id           BIGSERIAL PRIMARY KEY,
    costo_extra  DECIMAL(12, 2) NOT NULL DEFAULT 0,
    costo_aa     DECIMAL(12, 2) NOT NULL DEFAULT 0,
    costo_a      DECIMAL(12, 2) NOT NULL DEFAULT 0,
    costo_b      DECIMAL(12, 2) NOT NULL DEFAULT 0
);

-- =====================================================
-- Migración idempotente: agregar columnas nuevas en BD existente
-- =====================================================

-- inventario: nuevos tipos de huevo
ALTER TABLE inventario ADD COLUMN IF NOT EXISTS stock_aa INTEGER NOT NULL DEFAULT 0;
ALTER TABLE inventario ADD COLUMN IF NOT EXISTS stock_a  INTEGER NOT NULL DEFAULT 0;
ALTER TABLE inventario ADD COLUMN IF NOT EXISTS stock_b  INTEGER NOT NULL DEFAULT 0;

-- precio_publico: nuevos tipos de huevo
ALTER TABLE precio_publico ADD COLUMN IF NOT EXISTS precio_aa DECIMAL(12, 2) NOT NULL DEFAULT 0;
ALTER TABLE precio_publico ADD COLUMN IF NOT EXISTS precio_a  DECIMAL(12, 2) NOT NULL DEFAULT 0;
ALTER TABLE precio_publico ADD COLUMN IF NOT EXISTS precio_b  DECIMAL(12, 2) NOT NULL DEFAULT 0;

-- clientes: nuevos precios especiales y descuentos
ALTER TABLE clientes ADD COLUMN IF NOT EXISTS precio_especial_aa    DECIMAL(12, 2);
ALTER TABLE clientes ADD COLUMN IF NOT EXISTS precio_especial_a     DECIMAL(12, 2);
ALTER TABLE clientes ADD COLUMN IF NOT EXISTS precio_especial_b     DECIMAL(12, 2);
ALTER TABLE clientes ADD COLUMN IF NOT EXISTS descuento_precio_aa   DECIMAL(12, 2);
ALTER TABLE clientes ADD COLUMN IF NOT EXISTS descuento_precio_a    DECIMAL(12, 2);
ALTER TABLE clientes ADD COLUMN IF NOT EXISTS descuento_precio_b    DECIMAL(12, 2);

-- ventas existentes con tipo_producto = 'NORMAL' se migran a 'A'
UPDATE ventas SET tipo_producto = 'A' WHERE tipo_producto = 'NORMAL';

-- anulación de ventas (soft delete)
ALTER TABLE ventas ADD COLUMN IF NOT EXISTS anulada         BOOLEAN   NOT NULL DEFAULT FALSE;
ALTER TABLE ventas ADD COLUMN IF NOT EXISTS fecha_anulacion TIMESTAMP;

-- costo de liquidación por venta (nullable para compatibilidad con registros anteriores)
ALTER TABLE ventas ADD COLUMN IF NOT EXISTS costo_unitario DECIMAL(12, 2);

CREATE TABLE IF NOT EXISTS configuracion_factura (
    id                 BIGSERIAL    PRIMARY KEY,
    razon_social       VARCHAR(200) NOT NULL DEFAULT '',
    nit                VARCHAR(20)  NOT NULL DEFAULT '',
    direccion          VARCHAR(200) NOT NULL DEFAULT '',
    ciudad             VARCHAR(100) NOT NULL DEFAULT '',
    telefono           VARCHAR(50)  NOT NULL DEFAULT '',
    regimen            VARCHAR(150) NOT NULL DEFAULT 'No responsable de IVA',
    resolucion_numero  VARCHAR(50)  NOT NULL DEFAULT '',
    resolucion_fecha   DATE,
    resolucion_prefijo VARCHAR(10)  NOT NULL DEFAULT 'FAC',
    resolucion_desde   INTEGER      NOT NULL DEFAULT 1,
    resolucion_hasta   INTEGER      NOT NULL DEFAULT 9999,
    consecutivo_actual INTEGER      NOT NULL DEFAULT 1
);

CREATE TABLE IF NOT EXISTS facturas (
    id              BIGSERIAL     PRIMARY KEY,
    numero          VARCHAR(20)   NOT NULL UNIQUE,
    venta_id        BIGINT        REFERENCES ventas(id),
    cliente_id      BIGINT        NOT NULL REFERENCES clientes(id),
    fecha_emision   TIMESTAMP     NOT NULL DEFAULT NOW(),
    tipo            VARCHAR(20)   NOT NULL DEFAULT 'MANUAL',
    estado          VARCHAR(20)   NOT NULL DEFAULT 'EMITIDA',
    nombre_cliente  VARCHAR(200)  NOT NULL,
    nit_cliente     VARCHAR(30)   NOT NULL DEFAULT 'Sin NIT',
    tipo_producto   VARCHAR(20)   NOT NULL,
    cantidad        INTEGER       NOT NULL,
    precio_unitario DECIMAL(12,2) NOT NULL,
    total           DECIMAL(12,2) NOT NULL,
    tipo_pago       VARCHAR(20)   NOT NULL
);

-- =====================================================
-- Feature: notas internas por cliente
-- =====================================================
ALTER TABLE clientes ADD COLUMN IF NOT EXISTS notas TEXT;

-- =====================================================
-- Feature: carga de saldo anterior (migración digital)
-- =====================================================
CREATE TABLE IF NOT EXISTS carga_saldo (
    id          BIGSERIAL     PRIMARY KEY,
    cliente_id  BIGINT        NOT NULL REFERENCES clientes(id),
    monto       DECIMAL(12,2) NOT NULL,
    descripcion VARCHAR(300),
    fecha       TIMESTAMP     NOT NULL DEFAULT NOW()
);

-- =====================================================
-- Datos iniciales (idempotentes)
-- =====================================================

-- Fila única de inventario
INSERT INTO inventario (stock_extra, stock_aa, stock_a, stock_b)
SELECT 0, 0, 0, 0
WHERE NOT EXISTS (SELECT 1 FROM inventario);

-- Precio público inicial en 0 (el dueño lo configura antes de operar)
INSERT INTO precio_publico (precio_extra, precio_aa, precio_a, precio_b)
SELECT 0.00, 0.00, 0.00, 0.00
WHERE NOT EXISTS (SELECT 1 FROM precio_publico);

-- Precio de liquidación/costo inicial en 0 (configurable)
INSERT INTO precio_costo (costo_extra, costo_aa, costo_a, costo_b)
SELECT 0.00, 0.00, 0.00, 0.00
WHERE NOT EXISTS (SELECT 1 FROM precio_costo);

-- =====================================================
-- Limpieza de filas duplicadas en tablas singleton
-- Conserva solo la fila de menor id para garantizar
-- resultados deterministas en findFirstByOrderByIdAsc()
-- =====================================================
DELETE FROM inventario    WHERE id NOT IN (SELECT MIN(id) FROM inventario);
DELETE FROM precio_publico WHERE id NOT IN (SELECT MIN(id) FROM precio_publico);
DELETE FROM precio_costo   WHERE id NOT IN (SELECT MIN(id) FROM precio_costo);

-- Migración: hacer cliente_id nullable en ventas y facturas para permitir ventas
-- al público general sin necesidad de registrar ese cliente en la BD.
ALTER TABLE ventas    ALTER COLUMN cliente_id DROP NOT NULL;
ALTER TABLE facturas  ALTER COLUMN cliente_id DROP NOT NULL;

-- Migración: eliminar el cliente 'Público General' de la BD (ahora es solo un concepto de UI).
-- Primero desasociar las ventas que lo referenciaban (pasan a ser ventas sin cliente = público).
UPDATE ventas SET cliente_id = NULL
    WHERE cliente_id IN (SELECT id FROM clientes WHERE nombre = 'Público General');
-- Luego borrar sus dependencias y el registro.
DELETE FROM facturas WHERE cliente_id IN (SELECT id FROM clientes WHERE nombre = 'Público General');
DELETE FROM abonos   WHERE cliente_id IN (SELECT id FROM clientes WHERE nombre = 'Público General');
DELETE FROM creditos WHERE cliente_id IN (SELECT id FROM clientes WHERE nombre = 'Público General');
DELETE FROM clientes WHERE nombre = 'Público General';

-- Fila única de configuracion_factura
INSERT INTO configuracion_factura (razon_social, nit, direccion, ciudad, telefono, regimen,
    resolucion_numero, resolucion_prefijo, resolucion_desde, resolucion_hasta, consecutivo_actual)
SELECT '', '', '', '', '', 'No responsable de IVA', '', 'FAC', 1, 9999, 1
WHERE NOT EXISTS (SELECT 1 FROM configuracion_factura);

DELETE FROM configuracion_factura WHERE id NOT IN (SELECT MIN(id) FROM configuracion_factura);

-- =====================================================
-- Precisión de media canasta: stock_extra y stock_aa pasan a
-- NUMERIC(10,1) para representar 0.5 (media canasta abierta).
-- USING permite convertir desde INTEGER o desde NUMERIC sin error.
-- =====================================================
ALTER TABLE inventario
  ALTER COLUMN stock_extra TYPE DOUBLE PRECISION USING stock_extra::DOUBLE PRECISION,
  ALTER COLUMN stock_aa    TYPE DOUBLE PRECISION USING stock_aa::DOUBLE PRECISION;

-- =====================================================
-- Feature: jornadas de trabajo
-- Cada jornada representa una "hoja del cuaderno". Las ventas y
-- abonos se registran con la fecha de la jornada activa, no con
-- la fecha calendario. Al liquidar se cierra la jornada actual
-- y se abre automáticamente la del día siguiente.
-- =====================================================
CREATE TABLE IF NOT EXISTS jornadas (
    id          BIGSERIAL    PRIMARY KEY,
    fecha       DATE         NOT NULL UNIQUE,
    estado      VARCHAR(20)  NOT NULL DEFAULT 'ABIERTA',
    abierta_en  TIMESTAMP    NOT NULL DEFAULT NOW(),
    cerrada_en  TIMESTAMP
);

-- Jornada inicial: si la tabla acaba de crearse y está vacía,
-- crear la jornada de hoy para que el sistema funcione de inmediato.
INSERT INTO jornadas (fecha, estado, abierta_en)
SELECT CURRENT_DATE, 'ABIERTA', NOW()
WHERE NOT EXISTS (SELECT 1 FROM jornadas);

-- Migración: ampliar columna estado de VARCHAR(10) a VARCHAR(20) en BDs existentes.
ALTER TABLE jornadas ALTER COLUMN estado TYPE VARCHAR(20);

-- =====================================================
-- Feature: gastos del día
-- Gastos pagados con el efectivo de la bodega (bolsas, comida…).
-- Se registran con la fecha de la jornada y se restan del
-- efectivo al liquidar.
-- =====================================================
CREATE TABLE IF NOT EXISTS gastos (
    id            BIGSERIAL     PRIMARY KEY,
    fecha         DATE          NOT NULL,
    concepto      VARCHAR(100)  NOT NULL,
    monto         DECIMAL(12,2) NOT NULL CHECK (monto > 0),
    registrado_en TIMESTAMP     NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_gastos_fecha ON gastos (fecha);

-- =====================================================
-- Feature: mayoristas (cuentas especiales)
-- Mayoristas con precio acordado y saldo propio, separado de los
-- fiados de la bodega. Sus ventas descuentan del inventario.
-- =====================================================
CREATE TABLE IF NOT EXISTS mayoristas (
    id         BIGSERIAL     PRIMARY KEY,
    nombre     VARCHAR(100)  NOT NULL UNIQUE,
    notas      VARCHAR(300),
    activo     BOOLEAN       NOT NULL DEFAULT TRUE,
    saldo      DECIMAL(14,2) NOT NULL DEFAULT 0,
    creado_en  TIMESTAMP     NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS movimientos_mayorista (
    id              BIGSERIAL     PRIMARY KEY,
    mayorista_id    BIGINT        NOT NULL REFERENCES mayoristas(id),
    fecha           DATE          NOT NULL,
    tipo            VARCHAR(20)   NOT NULL,
    tipo_producto   VARCHAR(20),
    cantidad        INTEGER,
    precio_unitario DECIMAL(12,2),
    monto           DECIMAL(14,2) NOT NULL CHECK (monto > 0),
    medio_pago      VARCHAR(20),
    descripcion     VARCHAR(300),
    registrado_en   TIMESTAMP     NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_mov_mayorista_mayorista ON movimientos_mayorista (mayorista_id);
CREATE INDEX IF NOT EXISTS idx_mov_mayorista_fecha ON movimientos_mayorista (fecha);

-- =====================================================
-- Feature: deudas con proveedores
-- Lo que la distribuidora debe (carros de huevo, etc.). Los pagos
-- marcados desde_banco se restan del banco del día.
-- =====================================================
CREATE TABLE IF NOT EXISTS proveedores (
    id         BIGSERIAL     PRIMARY KEY,
    nombre     VARCHAR(100)  NOT NULL UNIQUE,
    notas      VARCHAR(300),
    activo     BOOLEAN       NOT NULL DEFAULT TRUE,
    saldo      DECIMAL(14,2) NOT NULL DEFAULT 0 CHECK (saldo >= 0),
    creado_en  TIMESTAMP     NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS movimientos_proveedor (
    id             BIGSERIAL     PRIMARY KEY,
    proveedor_id   BIGINT        NOT NULL REFERENCES proveedores(id),
    fecha          DATE          NOT NULL,
    tipo           VARCHAR(20)   NOT NULL,
    monto          DECIMAL(14,2) NOT NULL CHECK (monto > 0),
    desde_banco    BOOLEAN       NOT NULL DEFAULT FALSE,
    descripcion    VARCHAR(300),
    registrado_en  TIMESTAMP     NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_mov_proveedor_proveedor ON movimientos_proveedor (proveedor_id);
CREATE INDEX IF NOT EXISTS idx_mov_proveedor_fecha ON movimientos_proveedor (fecha);

-- =====================================================
-- Feature: otras ubicaciones de huevo (minibodega, casa…)
-- Stock propio en canastas enteras y movimientos de dejar/sacar.
-- con_bodega = el huevo viene de la bodega principal o va a ella.
-- =====================================================
CREATE TABLE IF NOT EXISTS ubicaciones (
    id           BIGSERIAL     PRIMARY KEY,
    nombre       VARCHAR(100)  NOT NULL UNIQUE,
    activa       BOOLEAN       NOT NULL DEFAULT TRUE,
    stock_extra  INTEGER       NOT NULL DEFAULT 0 CHECK (stock_extra >= 0),
    stock_aa     INTEGER       NOT NULL DEFAULT 0 CHECK (stock_aa >= 0),
    stock_a      INTEGER       NOT NULL DEFAULT 0 CHECK (stock_a >= 0),
    stock_b      INTEGER       NOT NULL DEFAULT 0 CHECK (stock_b >= 0)
);

CREATE TABLE IF NOT EXISTS movimientos_ubicacion (
    id             BIGSERIAL     PRIMARY KEY,
    ubicacion_id   BIGINT        NOT NULL REFERENCES ubicaciones(id),
    fecha          DATE          NOT NULL,
    tipo           VARCHAR(20)   NOT NULL,
    tipo_producto  VARCHAR(20)   NOT NULL,
    cantidad       INTEGER       NOT NULL CHECK (cantidad > 0),
    con_bodega     BOOLEAN       NOT NULL DEFAULT FALSE,
    descripcion    VARCHAR(300),
    registrado_en  TIMESTAMP     NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_mov_ubicacion_ubicacion ON movimientos_ubicacion (ubicacion_id);

-- =====================================================
-- Feature: entradas de huevo a la bodega, fechadas con la jornada.
-- Antes una carga solo sumaba al stock; con la fecha se sabe cuánto huevo
-- llegó cada día y se compara con la deuda registrada a proveedores.
-- =====================================================
CREATE TABLE IF NOT EXISTS entradas_inventario (
    id             BIGSERIAL     PRIMARY KEY,
    fecha          DATE          NOT NULL,
    tipo_producto  VARCHAR(20)   NOT NULL,
    cantidad       INTEGER       NOT NULL CHECK (cantidad > 0),
    registrado_en  TIMESTAMP     NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_entradas_inventario_fecha ON entradas_inventario (fecha);

-- =====================================================
-- Feature: liquidación del inventario (bloque de la hoja)
-- Por jornada: arqueo de la bodega (sistema vs contado), canastas en
-- otras ubicaciones, precio de liquidación por tipo y excepciones de
-- precio ("N canastas a precio X").
-- =====================================================
CREATE TABLE IF NOT EXISTS liquidacion_inventario (
    id           BIGSERIAL  PRIMARY KEY,
    fecha        DATE       NOT NULL UNIQUE,
    guardada_en  TIMESTAMP  NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS liquidacion_inventario_linea (
    liquidacion_id  BIGINT            NOT NULL REFERENCES liquidacion_inventario(id),
    tipo_producto   VARCHAR(20)       NOT NULL,
    sistema         DOUBLE PRECISION  NOT NULL,
    contado         DOUBLE PRECISION,
    ubicaciones     INTEGER           NOT NULL,
    precio_base     DECIMAL(12,2)     NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_liq_inv_linea ON liquidacion_inventario_linea (liquidacion_id);

CREATE TABLE IF NOT EXISTS liquidacion_inventario_excepcion (
    liquidacion_id  BIGINT            NOT NULL REFERENCES liquidacion_inventario(id),
    orden           INTEGER           NOT NULL,
    tipo_producto   VARCHAR(20)       NOT NULL,
    cantidad        DOUBLE PRECISION  NOT NULL,
    precio          DECIMAL(12,2)     NOT NULL,
    PRIMARY KEY (liquidacion_id, orden)
);

-- =====================================================
-- Feature: cierre de la ruta (hoja de liquidación)
-- La ruta no usa la app: cada noche pasa el total del cuaderno de
-- fiados de cada barrio, el efectivo neto, transferencias y reguero.
-- =====================================================
CREATE TABLE IF NOT EXISTS barrios_ruta (
    id      BIGSERIAL     PRIMARY KEY,
    nombre  VARCHAR(100)  NOT NULL UNIQUE,
    activo  BOOLEAN       NOT NULL DEFAULT TRUE
);

CREATE TABLE IF NOT EXISTS cierre_ruta (
    id              BIGSERIAL      PRIMARY KEY,
    fecha           DATE           NOT NULL UNIQUE,
    efectivo        DECIMAL(14,2)  NOT NULL CHECK (efectivo >= 0),
    transferencias  DECIMAL(14,2)  NOT NULL CHECK (transferencias >= 0),
    reguero         DECIMAL(14,2)  NOT NULL CHECK (reguero >= 0),
    guardado_en     TIMESTAMP      NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS cierre_ruta_fiado (
    cierre_id  BIGINT         NOT NULL REFERENCES cierre_ruta(id),
    orden      INTEGER        NOT NULL,
    barrio_id  BIGINT         NOT NULL REFERENCES barrios_ruta(id),
    barrio     VARCHAR(100)   NOT NULL,
    total      DECIMAL(14,2)  NOT NULL CHECK (total >= 0),
    PRIMARY KEY (cierre_id, orden)
);

-- =====================================================
-- Feature: hoja de banco del día (hoja de liquidación)
-- Saldo anterior + efectivo sin ganancias + transferencias
-- − pagos a proveedores desde el banco. Montos por concepto.
-- =====================================================
CREATE TABLE IF NOT EXISTS banco_dia (
    id              BIGSERIAL      PRIMARY KEY,
    fecha           DATE           NOT NULL UNIQUE,
    saldo_anterior  DECIMAL(14,2)  NOT NULL,
    guardado_en     TIMESTAMP      NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS banco_dia_linea (
    banco_id  BIGINT         NOT NULL REFERENCES banco_dia(id),
    concepto  VARCHAR(40)    NOT NULL,
    monto     DECIMAL(14,2)  NOT NULL,
    PRIMARY KEY (banco_id, concepto)
);

-- =====================================================
-- Feature: hoja de liquidación del día
-- Fiados + inventario + menuda (C y R) + mayoristas + banco.
-- Se compara con la hoja anterior. Montos por concepto.
-- =====================================================
CREATE TABLE IF NOT EXISTS hoja_liquidacion (
    id           BIGSERIAL  PRIMARY KEY,
    fecha        DATE       NOT NULL UNIQUE,
    guardada_en  TIMESTAMP  NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS hoja_liquidacion_linea (
    hoja_id   BIGINT         NOT NULL REFERENCES hoja_liquidacion(id),
    concepto  VARCHAR(40)    NOT NULL,
    monto     DECIMAL(14,2)  NOT NULL,
    PRIMARY KEY (hoja_id, concepto)
);

-- ─────────────────────────────────────────────────────────────────────────
-- Feature: ventas que salen de otra ubicación (minibodega…) en vez de la
-- bodega principal. NULL = bodega principal (todas las ventas anteriores).
-- ─────────────────────────────────────────────────────────────────────────
ALTER TABLE ventas ADD COLUMN IF NOT EXISTS ubicacion_id BIGINT REFERENCES ubicaciones(id);

-- =====================================================
-- Feature: carro de la ruta
-- Canastas que se cargan al carro (salen de la bodega principal o de
-- una ubicación) y las que sobran y vuelven (a la bodega o a una
-- ubicación). ubicacion_id NULL = bodega principal. Lo vendido en la
-- ruta = cargado − devuelto, por tipo y jornada.
-- =====================================================
CREATE TABLE IF NOT EXISTS movimientos_carro (
    id             BIGSERIAL     PRIMARY KEY,
    fecha          DATE          NOT NULL,
    tipo           VARCHAR(20)   NOT NULL,
    ubicacion_id   BIGINT        REFERENCES ubicaciones(id),
    tipo_producto  VARCHAR(20)   NOT NULL,
    cantidad       INTEGER       NOT NULL CHECK (cantidad > 0),
    registrado_en  TIMESTAMP     NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_mov_carro_fecha ON movimientos_carro (fecha);

-- ─────────────────────────────────────────────────────────────────────────
-- Feature: retiros y otros pagos del dueño. Salen del efectivo del día o
-- del banco y restan en la hoja de banco (RETIROS_EFECTIVO / RETIROS_BANCO).
-- No son gastos de la operación: no cambian la ganancia.
-- ─────────────────────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS retiros (
    id             BIGSERIAL      PRIMARY KEY,
    fecha          DATE           NOT NULL,
    origen         VARCHAR(20)    NOT NULL,
    concepto       VARCHAR(100)   NOT NULL,
    monto          DECIMAL(14,2)  NOT NULL CHECK (monto > 0),
    registrado_en  TIMESTAMP      NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_retiros_fecha ON retiros (fecha);

-- Carro de la ruta: cargas «para mañana» (se cargan la noche anterior) y
-- sobrante que se queda en el carro. Ese huevo pasa la noche en el carro y
-- cuenta en el inventario del día en que se registra.
ALTER TABLE movimientos_carro ADD COLUMN IF NOT EXISTS para_siguiente BOOLEAN NOT NULL DEFAULT FALSE;

-- Ventas a mayoristas que salen de otra ubicación (bodega de otro lugar)
-- en vez de la bodega principal. NULL = bodega principal.
ALTER TABLE movimientos_mayorista ADD COLUMN IF NOT EXISTS ubicacion_id BIGINT REFERENCES ubicaciones(id);

-- Las deudas a proveedores no van en la hoja de liquidación (se llevan aparte y
-- se abonan desde el banco). Quita ese renglón de las hojas que alcanzaron a
-- guardarlo. Idempotente.
DELETE FROM hoja_liquidacion_linea WHERE concepto = 'PROVEEDORES';

-- ─────────────────────────────────────────────────────────────────────────
-- Feature: monedas que entran a la menuda (un pago en monedas) o salen de
-- ella (monedas cambiadas por billetes). lugar = renglón de la hoja donde se
-- cuentan (C, R o el tarro de monedas pequeñas). En la hoja de banco restan
-- (MONEDAS_A_MENUDA) o suman (BILLETES_POR_MONEDAS), para que esa plata no se
-- cuente dos veces.
-- ─────────────────────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS movimientos_menuda (
    id             BIGSERIAL      PRIMARY KEY,
    fecha          DATE           NOT NULL,
    tipo           VARCHAR(20)    NOT NULL,
    lugar          VARCHAR(40)    NOT NULL,
    monto          DECIMAL(14,2)  NOT NULL CHECK (monto > 0),
    nota           VARCHAR(100),
    registrado_en  TIMESTAMP      NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_mov_menuda_fecha ON movimientos_menuda (fecha);

-- ─────────────────────────────────────────────────────────────────────────
-- Feature: huevo dañado (roto, podrido, cambiado a un cliente) o repuesto por
-- el proveedor. Mueve el inventario sin venta ni deuda; en la hoja explica
-- cuánto cambió su valor. ubicacion_id nulo = bodega principal.
-- ─────────────────────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS mermas (
    id             BIGSERIAL     PRIMARY KEY,
    fecha          DATE          NOT NULL,
    motivo         VARCHAR(20)   NOT NULL,
    tipo_producto  VARCHAR(20)   NOT NULL,
    cantidad       INTEGER       NOT NULL CHECK (cantidad > 0),
    ubicacion_id   BIGINT        REFERENCES ubicaciones(id),
    nota           VARCHAR(100),
    registrada_en  TIMESTAMP     NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_mermas_fecha ON mermas (fecha);
