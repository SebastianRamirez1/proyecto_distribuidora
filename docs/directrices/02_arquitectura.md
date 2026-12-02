---
titulo: Arquitectura de software
dominio: estructura, estilos, decisiones
cuando_usar: al iniciar un proyecto o cambiar límites entre módulos
version: 2.0
fecha: 2026-11-10
---

# 02 · Arquitectura

## 1. La ley que gobierna todo

**Todo es un trade-off.** No hay "mejor arquitectura";
hay la menos mala para unos atributos de calidad y un
contexto. `[E4][RICHARDS-FORD-2020]`

Antes de elegir estilo:

1. Nombrar los 3 atributos de calidad críticos de ESTE
   proyecto (lista en `04_qa_testing.md` §1).
2. Escribir qué se sacrifica a cambio.
3. Dejarlo en un ADR (§6).

Orientación por tipo de sistema `[E4]`:

| Sistema | Pesa más |
|---|---|
| Logística, inventario, ventas | Fiabilidad, rendimiento |
| App pública | Capacidad de interacción, seguridad |
| API interna | Mantenibilidad, observabilidad |
| Con datos personales | Seguridad, trazabilidad |

## 2. Principios estructurales

- **Dominio en el centro.** La lógica de negocio no
  importa nada del framework, del ORM ni de HTTP. Las
  dependencias apuntan hacia dentro (Clean Architecture).
  `[E4]`
- **Componente = frontera con contrato.** Unidad
  reemplazable, con responsabilidad única, interfaz
  explícita y restricciones de interacción. No es "una
  clase". `[E3][VALDES]`
- **Alta cohesión, bajo acoplamiento.** Es lo que decide
  si el código se podrá mantener. Se mide con análisis
  estático. `[E2][SAEED-2024]`
- **Interfaces estables y documentadas.** Son el
  mecanismo principal para limitar el acoplamiento.
  `[E3][VALDES]`
- **SOLID** dentro del módulo; **DDD** para nombrar y
  partir el dominio (lenguaje ubicuo, contextos
  delimitados, agregados). `[E4]`

Estructura base (ajustar nombres al stack):

```
src/
  modules/
    <contexto>/
      domain/        entidades, reglas
      application/   casos de uso, puertos
      infrastructure/ repos, clientes
      interface/     controladores, DTO
  shared/            utilidades transversales
```

Reglas de dependencia:

- `domain` no importa de nadie.
- `application` importa solo de `domain`.
- `infrastructure` e `interface` implementan puertos.
- Un módulo habla con otro por su API pública, nunca
  entrando a sus tablas ni a sus clases internas.

Hacer cumplir estas reglas con una herramienta
(ArchUnit en Java, `dependency-cruiser` o reglas de
ESLint en TypeScript), no con buena voluntad. `[E4]`

## 3. Cinco propiedades a diseñar desde el inicio

`[E2][ORTEGA-2026]`

| Propiedad | En la práctica |
|---|---|
| Modularidad | Módulos que cambian sin arrastrar a otros |
| Resiliencia | Timeouts, reintentos, degradación controlada |
| Observabilidad | Logs, métricas y trazas desde el día 1 |
| Gobernanza | Quién accede a qué dato y con qué permiso |
| Automatización | CI/CD, migraciones y despliegue sin pasos manuales |

Detalle operativo en `08_backend_datos_operacion.md`.

## 4. Elección de estilo

**Por defecto: monolito modular.** Un solo desplegable,
módulos con límites firmes.

Por qué: una revisión sistemática de 2025 (15 estudios
primarios) encuentra que el monolito modular se adopta
por despliegue más simple, mejor mantenibilidad y menos
orquestación, y que resulta más adecuado cuando los
microservicios añaden complejidad o coste excesivos.
También señala que falta evidencia comparativa sólida.
`[E2][MM-SLR-2025]`

| Estilo | Úsalo cuando | Coste |
|---|---|---|
| Monolito modular | Casi siempre al empezar | Disciplina de límites |
| Capas | CRUD simple | La lógica se filtra entre capas |
| Microservicios | Equipos o escalado realmente independientes | Red, datos distribuidos, operación |
| Eventos | Desacoplar y absorber picos | Idempotencia, orden, esquemas |
| Serverless | Carga irregular, poco estado | Arranque en frío, ataduras |

Condiciones para partir un módulo en servicio (deben
darse varias) `[E4]`:

- lo despliega un equipo distinto con otro ritmo,
- necesita escalar distinto y eso está medido,
- requiere aislamiento de fallos o de seguridad,
- su límite lleva meses estable.

Si el límite aún se mueve, no es un servicio todavía.

Regla: cada aumento de complejidad estructural debe
comprarse con un atributo de calidad concreto que la
opción más simple no daba.

## 5. Datos

- Cada módulo es dueño de sus tablas. Nadie más escribe
  en ellas.
- Una transacción no cruza módulos. Si hace falta
  coordinar: eventos de dominio y, si se publica fuera,
  patrón outbox.
- Las reglas de integridad viven en la base de datos
  (claves foráneas, `UNIQUE`, `CHECK`, `NOT NULL`),
  además de en el código.
- Modelo de lectura separado solo si hay un problema
  medido de consultas.

Más en `08_backend_datos_operacion.md` §3.

## 6. ADR — registro de decisiones

Un archivo por decisión en `docs/adr/NNNN-titulo.md`.

```markdown
# NNNN. <Decisión en una frase>

Fecha: AAAA-MM-DD
Estado: propuesta | aceptada | reemplazada por NNNN

## Contexto
Fuerzas en juego y atributos de calidad que pesan.

## Opciones
1. … (pros / contras)
2. …

## Decisión
Qué se eligió y por qué.

## Consecuencias
Qué se gana, qué se pierde, qué habrá que vigilar.
```

Escribir un ADR cuando la decisión es cara de revertir:
estilo, base de datos, proveedor de auth, framework,
forma de desplegar, modelo de permisos.

Los ADR son además el mejor contexto para un agente: son
cortos, estables y explican el porqué. `[E3][CC-BP]`

## 7. IA en la arquitectura

Si el sistema integra modelos de lenguaje, la
arquitectura cambia en tres puntos:

- la salida del modelo es entrada no confiable,
- el coste por petición es variable y hay que acotarlo,
- hace falta evaluación continua, no solo tests.

Todo eso está en `06_ia_en_el_producto.md`.

Sobre usar LLM para diseñar arquitectura: sirven como
copiloto para explorar opciones y documentar, con RAG y
un humano que decide. `[E3][GONCALVES-2025]` La decisión
y el ADR son responsabilidad humana.

## 8. Señales de que la arquitectura se está degradando

- Un cambio pequeño toca muchos módulos.
- Imports cruzados que saltan la API pública.
- Tests que necesitan levantar medio sistema.
- Código duplicado que crece. `[E3][GITCLEAR-2025]`
- Nadie puede explicar el límite de un módulo en una
  frase.

Reacción: parar, medir acoplamiento, restaurar límites
antes de añadir funcionalidad.
