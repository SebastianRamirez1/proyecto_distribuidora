---
titulo: Backend, datos y operación
dominio: API, base de datos, configuración, observabilidad
cuando_usar: al diseñar endpoints, esquemas, logs o el despliegue
version: 2.0
fecha: 2026-11-10
---

# 08 · Backend, datos y operación

Salvo donde se cita una norma, esta sección recoge
prácticas consolidadas de oficio `[E4]`. Son el punto de
partida; cada proyecto puede ajustar con un ADR.

## 1. Diseño de API

**Contrato primero.** Escribir el OpenAPI antes del
código y validarlo en CI. El contrato es la fuente de
verdad para servidor, cliente, tests y documentación.

**Recursos y verbos**

- Sustantivos en plural: `/api/v1/pedidos/{id}`.
- `GET` no cambia estado. `PUT` y `DELETE` son
  idempotentes.
- Códigos correctos: 200, 201, 204, 400, 401, 403, 404,
  409, 422, 429, 500.
- 401 es "no sé quién eres"; 403 es "sé quién eres y no
  puedes".

**Versionado.** En la ruta (`/v1/`). Los cambios
incompatibles van a versión nueva; los compatibles
(añadir campo opcional), no.

**Listas**

- Paginación obligatoria con tope de tamaño.
- Cursor en listas grandes o que cambian; `offset` solo
  en tablas pequeñas.
- Filtros y orden por lista blanca de campos.

**Errores.** Formato estándar *Problem Details*
(`application/problem+json`). `[E1][RFC9457]`

```json
{
  "type": "https://api.ejemplo.com/errores/stock",
  "title": "Stock insuficiente",
  "status": 409,
  "detail": "Quedan 3 unidades.",
  "instance": "/api/v1/pedidos/abc"
}
```

Nunca trazas ni SQL en la respuesta.

**Idempotencia.** Toda operación que cobra, descuenta
inventario o envía algo acepta una clave de idempotencia
y devuelve el mismo resultado si se repite.

**Validación.** En el borde, con esquema. Rechazar
campos desconocidos. Límites de longitud en todo.

**Respuestas.** Esquema de salida explícito: devuelve
solo lo declarado y evita filtrar campos internos.

**Seguridad de API.** Los tres primeros riesgos del
OWASP API Top 10:2023 son autorización rota a nivel de
objeto, autenticación rota y autorización rota a nivel
de propiedad. `[E1][OWASP-API-2023]` Comprobar siempre que el recurso
pertenece a quien lo pide. Ver `05_seguridad.md` §3.

## 2. Capa de aplicación

- Un caso de uso por operación de negocio; el
  controlador solo traduce.
- DTO en la frontera; las entidades de dominio no salen
  por HTTP.
- Transacción por caso de uso, lo más corta posible.
- Sin lógica de negocio en controladores, en el ORM ni
  en disparadores de base de datos.
- Fecha y hora en UTC; convertir solo al mostrar.
- Dinero en enteros (centavos) o decimal exacto; nunca
  en coma flotante.

## 3. Base de datos

**Esquema**

- Integridad en la base: claves foráneas, `NOT NULL`,
  `UNIQUE`, `CHECK`.
- Clave primaria sustituta; identificadores públicos no
  secuenciales en recursos sensibles.
- `created_at` y `updated_at` en toda tabla.
- Borrado lógico solo si hay requisito; complica todas
  las consultas.
- Índice en cada clave foránea y en cada columna por la
  que se filtra u ordena con frecuencia.

**Migraciones**

- Versionadas en el repo y aplicadas por el pipeline.
  Nunca cambios a mano en producción.
- Nunca editar una migración ya aplicada; se crea otra.
- Compatibles hacia atrás, en tres despliegues:

```
1. Expandir   añadir columna/tabla nueva (opcional)
2. Migrar     escribir en ambas, rellenar, leer la nueva
3. Contraer   quitar lo viejo cuando nadie lo use
```

- Operaciones que bloquean tablas grandes (índice,
  cambio de tipo): en modo concurrente y fuera de hora
  punta.
- Probar la migración contra una copia con volumen real.
- `prisma db push` solo en desarrollo y tests; en
  producción, `migrate deploy`.

**Consultas**

- Parametrizadas siempre.
- Vigilar N+1: cargar relaciones de forma explícita.
- Seleccionar solo las columnas necesarias.
- `EXPLAIN` en toda consulta nueva sobre tabla grande.
- Tiempo máximo por sentencia.
- Pool de conexiones dimensionado y con tiempo de
  espera.

**Concurrencia**

- Bloqueo optimista (columna de versión) para ediciones
  de usuario.
- Para inventario y saldos: actualización atómica con
  condición en el `WHERE`, o bloqueo de fila.

```sql
UPDATE producto
SET stock = stock - :n
WHERE id = :id AND stock >= :n;
```

Si no afecta filas, no había stock. Sin leer-y-luego-
escribir.

**Copias de seguridad**

- Automáticas, cifradas, en otra ubicación.
- Restauración ensayada con regularidad. Una copia que
  nunca se restauró no es una copia.
- Definir cuánto dato se puede perder (RPO) y cuánto se
  tarda en volver (RTO).

## 4. Configuración y entornos

- Configuración en variables de entorno, nunca en el
  código. Mismo artefacto en todos los entornos.
- Validar la configuración al arrancar y fallar pronto
  con mensaje claro si falta algo.
- `.env.example` al día con cada variable y su
  propósito.
- Paridad entre desarrollo y producción: misma base de
  datos y mismas versiones, con contenedores.
- Procesos sin estado; el estado va a la base o a la
  caché.
- Arranque rápido y apagado ordenado: al recibir
  `SIGTERM`, dejar de aceptar, terminar lo que está en
  curso y cerrar conexiones.

## 5. Observabilidad

Tres señales, correlacionadas por un identificador de
traza.

**Logs**

- Estructurados (JSON), a la salida estándar.
- Campos mínimos: marca de tiempo, nivel, mensaje,
  `trace_id`, `request_id`, id de usuario (no datos
  personales), ruta, duración, resultado.
- Niveles con criterio: `error` exige acción; `warn`
  es anómalo; `info` es evento de negocio.
- **Nunca** en logs: contraseñas, tokens, cabecera
  `Authorization`, números de tarjeta, datos personales.
- Neutralizar saltos de línea en datos del usuario
  antes de escribirlos: la inyección en logs falló en el
  88 % del código generado evaluado. `[E3][VERACODE-2025]`

**Eventos de seguridad a registrar siempre**
`[E1][OWASP-2025]`: inicio de sesión correcto y fallido,
cambio de contraseña o de permisos, acceso denegado,
operaciones administrativas, errores de validación
repetidos.

**Métricas**

- Por endpoint: tasa de peticiones, tasa de errores y
  duración (p50, p95, p99).
- Por recurso: uso y saturación (CPU, memoria, pool de
  conexiones, colas).
- De negocio: pedidos creados, pagos fallidos.

**Trazas**

- OpenTelemetry como estándar de instrumentación.
- Propagar el contexto entre servicios y a las consultas.

**Salud**

- `/health/live`: el proceso está vivo.
- `/health/ready`: puede atender (base y dependencias
  críticas responden).

## 6. Objetivos de nivel de servicio

- **SLI:** medida concreta (porcentaje de peticiones
  correctas en menos de 500 ms).
- **SLO:** objetivo sobre esa medida (99.5 % al mes).
- **Presupuesto de error:** lo que queda hasta el 100 %.
  Si se agota, se detienen las funcionalidades nuevas y
  se trabaja en fiabilidad.

Alertar por síntomas que ve el usuario (errores,
latencia), no por cada causa. Toda alerta debe ser
accionable y tener un procedimiento escrito.

Punto de partida para un proyecto pequeño:

| SLI | SLO inicial |
|---|---|
| Disponibilidad | 99.5 % mensual |
| Latencia p95 | < 500 ms en API, < 2 s en página |
| Tasa de error | < 1 % |

## 7. Resiliencia

- **Tiempo máximo en toda llamada externa.** Sin
  excepción.
- **Reintentos** solo en operaciones idempotentes, con
  espera exponencial y aleatoriedad, y con tope.
- **Cortacircuitos** hacia dependencias que fallan.
- **Degradación controlada:** qué sigue funcionando si
  cae la caché, el correo o el proveedor de IA.
- **Colas** para trabajo lento o diferible; consumidores
  idempotentes y cola de mensajes fallidos.
- **Límites** de tasa, de tamaño y de concurrencia.
- **Fallar cerrado** ante lo inesperado.
  `[E1][OWASP-2025]`

## 8. Caché

- Cachear solo con un problema medido.
- Definir desde el inicio cómo se invalida; si no se
  sabe, usar caducidad corta.
- La clave incluye todo lo que cambia la respuesta,
  incluido el usuario o sus permisos. Nunca servir a un
  usuario lo cacheado para otro.
- La caché es prescindible: el sistema funciona, más
  lento, sin ella.

## 9. Contenedores

```dockerfile
# Etapa de build
FROM node:20-alpine@sha256:<digest> AS build
WORKDIR /app
COPY package*.json ./
RUN npm ci --ignore-scripts
COPY . .
RUN npm run build

# Etapa final
FROM node:20-alpine@sha256:<digest>
WORKDIR /app
ENV NODE_ENV=production
COPY --from=build /app/dist ./dist
COPY --from=build /app/node_modules ./node_modules
USER node
EXPOSE 3000
HEALTHCHECK CMD wget -qO- \
  http://localhost:3000/health/live || exit 1
CMD ["node", "dist/main.js"]
```

- `.dockerignore` con `.git`, `.env`, `node_modules`.
- Una responsabilidad por contenedor.
- Límites de CPU y memoria.
- Más en `05_seguridad.md` §10.

## 10. Documentación mínima del repo

| Archivo | Contiene |
|---|---|
| `README.md` | Qué es, cómo levantarlo en 5 minutos |
| `CLAUDE.md` / `AGENTS.md` | Reglas para agentes |
| `docs/adr/` | Decisiones de arquitectura |
| `docs/directrices/` | Este directorio |
| `.env.example` | Variables necesarias |
| `openapi.yaml` | Contrato de la API |
| `CHANGELOG.md` | Cambios por versión |
| `docs/runbook.md` | Cómo desplegar, revertir y atender alertas |

Regla: si un paso solo existe en la cabeza de alguien,
no existe.

## 11. Notas por stack

**Java / Spring Boot**

- Inyección por constructor; nada de inyección en campo.
- `@Transactional` en la capa de aplicación.
- `open-in-view=false`.
- DTO con `record`; validación con Bean Validation.
- Migraciones con Flyway o Liquibase.
- Tests de integración con Testcontainers.
- Reglas de arquitectura con ArchUnit.

**Node / TypeScript**

- `strict: true`. Sin `any` salvo justificación.
- Validación en tiempo de ejecución con esquema (Zod,
  TypeBox o esquemas de Fastify).
- Toda promesa se espera o se maneja.
- Versión de Node fijada (`engines`, `.nvmrc`).

**Python / FastAPI**

- Tipos en todo; Pydantic en la frontera.
- Dependencias fijadas con hashes.
- Migraciones con Alembic.
- Sin operaciones bloqueantes dentro de rutas `async`.
