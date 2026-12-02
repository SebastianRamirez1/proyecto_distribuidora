---
titulo: Checklists por fase
dominio: puertas de calidad
cuando_usar: al iniciar un proyecto, cerrar un PR o publicar
version: 2.0
fecha: 2026-11-10
---

# 09 · Checklists

Cada punto remite al archivo donde está la regla.

## A. Arranque de proyecto

**Producto**

- [ ] Problema, usuario y resultado esperado en una
      página
- [ ] 3 atributos de calidad críticos elegidos (04 §1)
- [ ] Métricas y umbrales de aceptación definidos (04 §3)

**Arquitectura**

- [ ] Estilo elegido y justificado en un ADR (02 §4, §6)
- [ ] Estructura de módulos y regla de dependencias (02 §2)
- [ ] Modelo de datos inicial y dueño de cada tabla (02 §5)

**Seguridad**

- [ ] Nivel ASVS decidido (05 §1)
- [ ] Modelado de amenazas de los flujos sensibles (05 §6)
- [ ] ¿Hay datos personales? Autorización, finalidad y
      borrado diseñados (05 §9)
- [ ] Gestor de secretos elegido; `.env.example` creado

**Repositorio**

- [ ] `main` protegido con ruleset (03 §2)
- [ ] `README.md`, `CLAUDE.md`, `docs/adr/`,
      `docs/directrices/` (08 §10)
- [ ] Linter, formateador y typecheck configurados
- [ ] Hook de pre-commit con escaneo de secretos

**Pipeline**

- [ ] CI con lint, typecheck, build y tests (03 §7)
- [ ] Acciones fijadas por SHA; `permissions` mínimas
      (03 §8)
- [ ] `ignore-scripts=true` y lockfile commiteado (05 §5)
- [ ] SAST, SCA y escaneo de secretos en CI (05 §7)
- [ ] Alertas de dependencias activadas

**IA**

- [ ] Reglas de uso de IA escritas en `CLAUDE.md` (01 §5)
- [ ] Comando de verificación que el agente puede correr
- [ ] Permisos del agente acotados (01 §7)

## B. Antes de empezar una tarea

- [ ] ¿Cabe en una frase? Si no, spec (01 §6)
- [ ] Código implicado leído
- [ ] Criterio de "hecho" y cómo se verifica, escritos
- [ ] Rama nueva desde `main` actualizado
- [ ] Sesión de agente limpia

## C. Definición de hecho (por tarea)

- [ ] Cumple los criterios de aceptación
- [ ] Tests nuevos que fallan sin el cambio y pasan con él
- [ ] Suite completa, typecheck y lint en verde, con la
      salida a la vista
- [ ] Sin `console.log`, código comentado ni TODO sin
      ticket
- [ ] Sin secretos ni datos reales
- [ ] Errores manejados; falla cerrado
- [ ] Logs útiles y sin datos personales
- [ ] Migración compatible hacia atrás, si hay
- [ ] Contrato de API y documentación actualizados
- [ ] Interfaz: revisada a 375 px, con teclado y con
      contraste comprobado (07 §9)

## D. Antes de abrir el PR

- [ ] Un solo propósito; tamaño revisable (03 §5)
- [ ] Rama al día con `main`
- [ ] Commits convencionales (03 §4)
- [ ] Cuerpo del PR con qué, por qué, cómo probar y
      evidencia
- [ ] Declarado qué partes hizo la IA y qué se revisó a
      mano

## E. Revisión de código generado por IA

Revisar como si viniera de un tercero no confiable
(01 §1).

**Corrección**

- [ ] Hace lo que pide la spec, no "algo parecido"
- [ ] Casos borde: vacío, nulo, límite, duplicado,
      concurrente
- [ ] Los tests prueban comportamiento y no se
      debilitaron
- [ ] No hay errores silenciados ni tests saltados

**Seguridad**

- [ ] Autorización en servidor en cada operación nueva
- [ ] Entrada validada con esquema
- [ ] SQL parametrizado
- [ ] Salida codificada; sin `innerHTML` con datos del
      usuario
- [ ] Datos del usuario neutralizados antes de ir al log
- [ ] Sin credenciales, ni reales ni "de ejemplo"

**Dependencias**

- [ ] Cada paquete nuevo existe y es el que se pretendía
- [ ] Versión fijada; lockfile actualizado
- [ ] No duplica una dependencia existente
- [ ] Acciones por SHA; imágenes por digest

**Mantenibilidad**

- [ ] Reutiliza lo que ya existía; no duplica
- [ ] Respeta los límites entre módulos
- [ ] Sin abstracciones ni código defensivo que nadie
      pidió
- [ ] Nada cambiado fuera del alcance

## F. Antes de cada release

- [ ] Suite completa y regresión en verde (04 §5)
- [ ] E2E de los flujos críticos en staging
- [ ] DAST sobre staging (05 §7)
- [ ] Cero vulnerabilidades críticas o altas sin
      justificar (05 §8)
- [ ] SBOM generado; artefacto firmado (05 §5)
- [ ] Rendimiento bajo la carga esperada (04 §12)
- [ ] Core Web Vitals dentro de "bueno" (07 §10)
- [ ] Accesibilidad: axe sin errores y pasada manual
- [ ] Migraciones probadas con volumen real (08 §3)
- [ ] Plan de reversión escrito y ensayado (03 §9)
- [ ] Copia de seguridad reciente y restaurable
- [ ] Cabeceras de seguridad y TLS comprobados (05 §3)
- [ ] Notas de versión

## G. Después del release

- [ ] Vigilar tasa de error, latencia y logs 24–48 h
- [ ] Vigilar inicios de sesión fallidos y picos raros
- [ ] Comprobar métricas de negocio
- [ ] Registrar defectos de producción con test que los
      reproduzca
- [ ] Actualizar el modelo de amenazas si hubo incidente
- [ ] Anotar las métricas de entrega (03 §10)

## H. Función con LLM (extra)

- [ ] Justificado que hace falta un modelo (06 §1)
- [ ] La salida se valida con esquema antes de usarse
- [ ] La autorización la hace el código, no el modelo
- [ ] Tríada letal evitada (06 §7)
- [ ] Topes de tokens, pasos y gasto
- [ ] Aprobación humana en acciones irreversibles
- [ ] Nada secreto en el prompt
- [ ] Conjunto de evaluación en el repo y en CI (06 §8)
- [ ] Trazas con versión de prompt y de modelo
- [ ] Comportamiento definido si el proveedor falla
- [ ] Datos personales minimizados antes de enviarlos

## I. Mensual

- [ ] Actualizar dependencias respetando el periodo de
      espera
- [ ] Revisar CVE abiertos y su justificación
- [ ] Rotar secretos de larga vida
- [ ] Ensayar una restauración de copia de seguridad
- [ ] Podar `CLAUDE.md` y estas directrices
- [ ] Revisar tendencias: tamaño de PR, duplicación,
      cambios revertidos
