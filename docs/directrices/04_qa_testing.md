---
titulo: QA y testing
dominio: calidad, pruebas, métricas
cuando_usar: al escribir, revisar o planificar pruebas
version: 2.0
fecha: 2026-11-10
---

# 04 · QA y testing

La calidad se diseña desde el principio; no se añade al
final.

## 1. Marco: ISO/IEC 25010:2023

La edición vigente tiene **nueve** características (la de
2011 tenía ocho). `[E1][ISO-25010-2023]`

| Característica | Pregunta |
|---|---|
| Adecuación funcional | ¿Hace lo que debe? |
| Eficiencia de desempeño | ¿Responde a tiempo con la carga real? |
| Compatibilidad | ¿Convive e interopera? |
| Capacidad de interacción | ¿Se puede usar sin fricción? |
| Fiabilidad | ¿Falla poco y se recupera? |
| Seguridad | ¿Protege datos y accesos? |
| Mantenibilidad | ¿Se puede cambiar sin romper? |
| Flexibilidad | ¿Se adapta, escala, se instala? |
| Protección (safety) | ¿Evita daño a personas o bienes? |

Cambios frente a 2011: se añade *Safety*; "Usabilidad"
pasa a "Capacidad de interacción" (con inclusividad y
autodescripción); "Portabilidad" pasa a "Flexibilidad"
(con escalabilidad); Seguridad gana "resistencia".

Regla: al inicio, elegir las 3 críticas para el proyecto
y definir cómo se medirá cada una.

**Calidad en uso.** Un sistema puede pasar todos sus
tests y fallar con usuarios reales. Medir también
efectividad, eficiencia, satisfacción, ausencia de riesgo
y cobertura de contexto. `[E2][SALOMON-2022]`

## 2. Los tres pilares de un programa de medición

`[E2][OLSINA]`

- **Qué medir**: métricas acordadas.
- **Cómo medir**: método, herramienta y criterio de
  aceptación.
- **Cuándo actuar**: umbral que dispara una intervención.

Las métricas se eligen según la aplicación y el objetivo
de negocio; no hay un juego universal. `[E2][PITCHIKALA-2024]`

## 3. Métricas y umbrales

Los umbrales de esta sección son **convenciones de
oficio** `[E4]`: punto de partida, se ajustan por
proyecto. Los papers del corpus definen las métricas,
no estos números.

**Proceso**

| Métrica | Umbral de partida |
|---|---|
| Cobertura en módulos críticos | 70–80 % |
| Puntuación de mutación en dominio | ≥ 60 % |
| Defectos que escapan a producción | Tendencia a la baja |
| Tests inestables (flaky) | 0 tolerados en `main` |
| Duración del pipeline de PR | < 10 min |

**Producto**

| Métrica | Umbral de partida |
|---|---|
| Tiempo de respuesta (p95) | < 2 s en acciones normales |
| Disponibilidad | ≥ 99.5 % |
| Tasa de error | < 1 % |
| SUS | ≥ 68 aceptable, ≥ 80 bueno |
| Éxito en tarea clave | ≥ 85 % |

La cobertura dice qué código se ejecutó, no si los tests
detectan fallos. Por eso se complementa con mutación (§6).

Dato de referencia sobre automatizar: un caso reportado
en una revisión indica +50 % de defectos detectados y
−60 % de tiempo de pruebas. Es un solo proyecto;
orientativo, no ley. `[E2][NEELAPU-2025]` (evidencia débil)

## 4. Shift-left y forma de la suite

Detectar en desarrollo cuesta una fracción de detectar en
producción.

```
        /\        E2E: pocos, lentos
       /--\
      /    \      Integración
     /------\
    /        \    Unitarios: muchos, rápidos
   /__________\
```

Si hay más E2E que unitarios, la suite es frágil.

Ajuste moderno `[E4]`: en servicios con mucha
entrada/salida (API + base de datos), los tests de
integración contra dependencias reales en contenedor
suelen dar más confianza por minuto que los unitarios con
mocks. Regla: mock solo en la frontera con terceros;
base de datos y caché, reales.

| Capa | Herramientas |
|---|---|
| Unitario | Vitest, Jest, JUnit 5, pytest |
| Integración | Testcontainers, servicios en CI |
| API / contrato | REST Assured, Postman, Pact, esquema OpenAPI |
| E2E web | Playwright |
| Rendimiento | k6, JMeter |
| Accesibilidad | axe, Lighthouse |

## 5. Qué tipo de prueba y cuándo

| Tipo | Cuándo |
|---|---|
| Unitaria | Cada función o regla nueva |
| Integración | Al conectar módulos o servicios |
| Contrato | Cada vez que cambia una API |
| Sistema / E2E | Antes de cada release (flujos críticos) |
| Regresión | Tras cada cambio (automática) |
| Aceptación (UAT) | Antes de entregar al cliente |
| Rendimiento | Antes de exponer a carga real |
| Seguridad | Ver `05_seguridad.md` §7 |
| Accesibilidad | Cada cambio de interfaz |

UAT confirma que cumple la necesidad, pero no basta para
garantizar el éxito: hace falta medición continua durante
toda la vida del sistema. `[E2][PITCHIKALA-2024]`

## 6. Técnicas que suben el nivel

**Mutación.** Se introducen fallos pequeños en el código
y se comprueba si algún test los detecta. En Google, con
casi 15 millones de mutantes en seis años, quienes
recibían mutantes escribieron más tests y de mejor
calidad. `[E2][PETROVIC-2021]` Aplicarla al dominio, no a
todo. Herramientas: Stryker (JS/TS), PIT (Java),
mutmut (Python).

**Basadas en propiedades.** En vez de ejemplos, se
declara una propiedad que debe cumplirse siempre y se
generan entradas. Ideal para cálculos, parsers,
conversión de unidades, totales de inventario y precios.
Herramientas: fast-check, jqwik, Hypothesis. `[E4]`

**Contrato.** El esquema de la API es la fuente de
verdad; se valida que servidor y cliente lo cumplen.

**Fuzzing.** Entradas malformadas en todo lo que procese
datos no confiables. Cubre el riesgo A10 de OWASP.
`[E1][OWASP-2025]`

## 7. Tests y agentes de IA

Reglas:

1. **El test va antes o por separado.** Dar al agente los
   casos esperados y que implemente hasta pasarlos, o que
   una sesión escriba tests y otra el código.
   `[E3][CC-BP]`
2. **Reproducir antes de arreglar.** Todo bug empieza por
   un test que falla.
3. **Prohibido** debilitar una aserción, saltar un test o
   capturar y callar una excepción para "ponerlo verde".
4. **Tests que prueban comportamiento**, no la
   implementación. Un test generado que solo repite lo
   que hace el código no protege nada: comprobarlo con
   mutación.
5. **Nada de datos reales** en fixtures.
6. **Evidencia**: pegar la salida de la ejecución.

Riesgo conocido: el código generado tiende a duplicar en
vez de reutilizar. `[E3][GITCLEAR-2025]` Los tests
duplicados también son deuda; usar builders y factories.

## 8. Estructura de un buen test

```
dado   un estado inicial explícito
cuando ocurre una acción
entonces se observa un resultado
```

- Un motivo de fallo por test.
- Nombre que describe el comportamiento:
  `rechaza_pedido_si_no_hay_stock`.
- Sin orden entre tests; cada uno prepara lo suyo.
- Sin `sleep`; esperar por condición.
- Reloj y aleatoriedad inyectados.
- Rápidos: los unitarios en milisegundos.

## 9. Base de datos compartida en tests paralelos

Vitest corre archivos en paralelo. Si comparten base:

```typescript
beforeEach(async () => {
  // Solo las tablas de ESTE módulo
  await prisma.miModelo.deleteMany();
  await redis.flushdb();
});
```

No hacer `prisma.user.deleteMany()` global: rompe claves
foráneas de otros archivos que corren a la vez.

Usuario único por test:

```typescript
const email = `test.${Date.now()}@empresa.com`;
```

Mejor aún `[E4]`: un esquema o base por worker, o una
transacción por test que se revierte al final.

Esquemas de respuesta en Fastify: declarar cada
propiedad. `{ type: 'object' }` sin `properties`
serializa `{}`.

```typescript
user: {
  type: 'object',
  properties: {
    id:    { type: 'string' },
    email: { type: 'string' },
    role:  { type: 'string' },
  },
},
```

## 10. Clasificación de defectos

| Severidad | Qué es | Acción |
|---|---|---|
| Crítica | Caída o pérdida de datos | Bloquea release |
| Alta | Función principal rota | Antes del release |
| Media | Función secundaria | Siguiente sprint |
| Baja | Cosmético | Backlog |

Tipos de error a registrar: sintaxis, lógico, semántico,
de ejecución. `[E2][HUSSAIN-2025]`

Todo defecto que llega a producción genera: un test que
lo reproduce, la corrección y una nota de causa raíz.

## 11. Calidad estructural

- Medir acoplamiento y cohesión con análisis estático
  (SonarQube o equivalente) en cada PR.
- Métricas de clase útiles: CBO (acoplamiento), RFC
  (respuesta), WMC (complejidad). `[E2][PRYKHODKO-2025]`
- Umbral de complejidad ciclomática por función: ~10
  como alerta. `[E4]`
- Deuda nueva: cero. La heredada se paga por partes.

## 12. Rendimiento

- Definir el presupuesto antes de optimizar: p95 de
  latencia, peticiones por segundo, tamaño de respuesta.
- Probar con volumen realista de datos, no con 10 filas.
- Buscar primero consultas N+1 e índices que faltan.
- Para web, los umbrales de Core Web Vitals están en
  `07_uxui_frontend.md` §10.
