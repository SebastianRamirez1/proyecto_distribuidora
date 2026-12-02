---
titulo: Directrices de Ingeniería v2 — Índice y enrutador
version: 2.0
fecha: 2026-11-10
reemplaza: DIRECTRICES_INGENIERIA.md (v1, 2026-06)
uso: leer SIEMPRE primero; decide qué otro archivo cargar
---

# Directrices de Ingeniería v2

Base de conocimiento para arrancar y mantener cualquier
proyecto de software, con o sin IA. Está escrita para que
un agente (Claude Code u otro) la consulte por partes.

## 1. Cómo se usa (regla de carga)

No cargues todo. Carga este índice y luego SOLO el archivo
que la tarea necesita. El contexto es un recurso finito:
cuanto más se llena, peor rinde el modelo [ANTHROPIC-CE].

| Si la tarea es… | Lee |
|---|---|
| Trabajar con un agente de IA | `01_desarrollo_con_ia.md` |
| Diseñar o cambiar estructura | `02_arquitectura.md` |
| Ramas, PR, pipeline | `03_git_y_cicd.md` |
| Escribir o revisar tests | `04_qa_testing.md` |
| Auth, datos, dependencias | `05_seguridad.md` |
| Meter un LLM en el producto | `06_ia_en_el_producto.md` |
| Interfaz, CSS, accesibilidad | `07_uxui_frontend.md` |
| API, base de datos, logs | `08_backend_datos_operacion.md` |
| Cerrar una fase o un PR | `09_checklists.md` |
| Saber de dónde sale una regla | `FUENTES.md` |

Archivos de apoyo:

- `CLAUDE.md` — plantilla corta para la raíz de cada repo.
- `rag_chunks.jsonl` — el mismo contenido troceado por
  sección, listo para un vector store si algún día hace
  falta (ver `06_ia_en_el_producto.md` §3).

## 2. Prioridad cuando dos reglas chocan

1. Seguridad
2. Corrección (tests, datos íntegros)
3. Arquitectura y mantenibilidad
4. UX/UI
5. Estilo

La instrucción explícita del usuario en la conversación
manda sobre cualquier regla de aquí, salvo que rompa una
regla de seguridad marcada como NO NEGOCIABLE.

## 3. Leyenda de evidencia

Cada regla lleva una etiqueta. Sirve para saber cuánto
pesa y cuándo se puede discutir.

| Etiqueta | Significa |
|---|---|
| `[E1]` | Norma o estándar (ISO, NIST, OWASP, W3C, IETF, ley) |
| `[E2]` | Estudio revisado por pares o experimento controlado |
| `[E3]` | Informe de industria, documentación del fabricante, tesis o preprint |
| `[E4]` | Convención de oficio o experiencia propia |

Entre corchetes va la clave de la fuente, por ejemplo
`[OWASP-2025]`. Todas están en `FUENTES.md` con su enlace
y con el estado de verificación.

## 4. Las 12 reglas que aplican siempre

1. Nada se da por terminado sin una comprobación
   ejecutada y su salida a la vista (test, build, captura).
   `[E3][CC-BP]`
2. Cambios pequeños. Un PR, una intención. `[E3][DORA-2025]`
3. Todo entra por Pull Request con CI en verde. `[E4]`
4. Los secretos nunca van en el código ni en el historial.
   `[E1][OWASP-2025]`
5. La autorización se valida en el servidor en cada
   petición. Denegar por defecto. `[E1][OWASP-2025]`
6. Toda entrada externa se valida en el servidor. Toda
   consulta SQL es parametrizada. `[E1][OWASP-2025]`
7. Antes de añadir una dependencia: comprobar que existe,
   quién la mantiene y fijar la versión. `[E2][SPRACKLEN-2025]`
8. La lógica de dominio no depende del framework, de la
   base de datos ni del transporte. `[E4]`
9. Se elige la arquitectura más simple que cumple los
   atributos de calidad críticos. `[E2][MM-SLR-2025]`
10. Texto de cuerpo ≥ 16 px, contraste ≥ 4.5:1, foco
    visible, todo operable con teclado. `[E1][WCAG-2.2]`
11. Errores: fallar cerrado y sin filtrar detalles
    internos. `[E1][OWASP-2025]`
12. Lo que escribe una IA se revisa como código de un
    tercero no confiable. `[E2][PERRY-2023]`

## 5. Qué cambió frente a la v1

Correcciones a datos que la v1 arrastraba:

- ISO/IEC 25010 ya no tiene 8 características sino 9
  (edición 2023). Ver `04_qa_testing.md` §1.
- SLSA no tiene "4 niveles": la pista Build va de L0 a L3
  y la v1.2 añade una pista Source. Ver `05_seguridad.md` §5.
- El OWASP Top 10 para LLM vigente es la edición 2026
  (agosto de 2026), no la 2025. Ver `06_ia_en_el_producto.md` §5.
- El objetivo táctil de 44 px es recomendación; el mínimo
  normativo de WCAG 2.2 AA es 24 × 24 px.
- Flujo de ramas: el modelo por defecto pasa a ramas
  cortas sobre `main`; `develop` queda como variante.
- Se retiran cifras que no pude trazar a su fuente
  (detalle en `FUENTES.md` §6).

Secciones nuevas:

- `01_desarrollo_con_ia.md` completo.
- Seguridad de agentes y de la cadena de suministro con
  los incidentes de npm de 2026.
- `08_backend_datos_operacion.md` completo.
- Core Web Vitals y los criterios nuevos de WCAG 2.2.

## 6. Mantenimiento

- Revisar cada 6 meses o cuando salga una edición nueva de
  OWASP, DORA, WCAG o NIST SSDF.
- Al cambiar una regla: actualizar la fuente en
  `FUENTES.md` y volver a generar `rag_chunks.jsonl`.
- Si una regla lleva 6 meses sin usarse, borrarla.
