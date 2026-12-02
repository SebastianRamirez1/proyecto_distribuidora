---
titulo: UX/UI y frontend
dominio: interfaz, accesibilidad, rendimiento web
cuando_usar: al construir, revisar o mejorar cualquier pantalla
version: 2.0
fecha: 2026-11-10
---

# 07 · UX/UI y frontend

## 0. Orden de prioridad

Ante una tarea de interfaz, revisar en este orden:

1. ¿Es accesible y operable? (§9)
2. ¿Reduce carga cognitiva? (§1)
3. ¿La jerarquía guía al objetivo? (§2)
4. ¿La navegación es predecible? (§3)
5. ¿Se lee bien? (§4)
6. ¿La acción principal es inequívoca? (§5)
7. ¿Genera confianza? (§6)
8. ¿Funciona en móvil? (§7)
9. ¿Es consistente con el sistema? (§8)
10. ¿Carga y responde rápido? (§10)

Accesibilidad sube al primer lugar frente a la v1: es
norma, no preferencia.

## 1. Carga cognitiva

Base teórica: hay tres cargas. La **intrínseca** es la
dificultad del contenido. La **extrínseca** la causa el
diseño y es la que se puede y se debe reducir. La
**germana** es el esfuerzo útil de comprender.
`[E2][DAREJEH-2024][BALASM-2025]`

Una carga alta lleva a menos comprensión, más errores y
desinterés. `[E2][BALASM-2025]` En pantallas pequeñas el
mal diseño eleva aún más la carga extrínseca.
`[E2][FAUDZI-2024]`

Reglas:

- **Trocear.** Como máximo 3–4 párrafos sin un elemento
  que separe (título, lista, imagen, tarjeta). `[E4]`
- **Listas cortas.** Agrupar a partir de ~7 elementos.
  `[E4]`
- **Encabezados escaneables.** Leyendo solo los títulos
  se debe entender la estructura.
- **Decoración con función.** Cada borde, sombra o
  degradado debe guiar la atención, separar o comunicar
  estado. Si no, fuera.
- **Textos del sistema claros.** Mensajes, botones y
  ayudas son donde el diseñador sí influye en la carga
  intrínseca. `[E2][SALYHA-2025]`
- **Dar control al usuario.** Tipografía y esquema de
  color dan resultados contradictorios según la persona;
  lo óptimo es permitir ajuste (tamaño, tema, densidad).
  `[E2][SALYHA-2025]`
- **Estado visible.** Todo elemento interactivo tiene
  `:hover`, `:focus-visible`, activo y deshabilitado.

## 2. Jerarquía visual

- **Un protagonista por sección.** Un solo elemento de
  máximo peso; nada compite con él. `[E4]`
- **Escala tipográfica de 3 niveles mínimo.**

| Nivel | Tamaño | Notas |
|---|---|---|
| `h1` | ≥ 3rem | peso 700 |
| `h2` | 2–3.4rem | |
| `h3` | 1.2–1.5rem | |
| cuerpo | 1–1.15rem | interlineado 1.6–1.75 |

- **Máximo 2 familias tipográficas.**
- **Primer pantallazo:** identidad, propuesta de valor en
  ≤ 15 palabras y una acción.
- **El color de acento es señal, no decoración.** Solo en
  elementos interactivos, estados y cifras clave. Nunca
  en párrafos.
- **No depender solo del color** para comunicar estado:
  añadir icono o texto. `[E1][WCAG-2.2]`

## 3. Navegación

Una navegación deficiente se asocia con abandono: en el
caso estudiado, rebote del 52.54 % antes del rediseño.
`[E2][ASHFIYAENI-2024]`

- Estado activo siempre visible, con
  `aria-current="page"` (o `"true"` en anclas internas).
- Con cabecera fija: `scroll-padding-top` ≥ su altura.
  Además lo exige el criterio 2.4.11 (el foco no puede
  quedar tapado). `[E1][WCAG-2.2]`
- Etiquetas reconocibles sin contexto. Máximo ~6 en el
  menú principal.
- Enlace "Saltar al contenido" al inicio del `<body>`.
- La ayuda, si se repite entre páginas, va siempre en el
  mismo sitio (criterio 3.2.6). `[E1][WCAG-2.2]`
- Lenguaje del usuario, no del sistema: el problema de
  usabilidad más frecuente en un estudio con 77 grupos
  de problemas fue la falta de correspondencia entre la
  app y el mundo real. `[E2][SAKSONO-2024]`

## 4. Tipografía y legibilidad

- Ancho de línea del cuerpo: 50–75 caracteres
  (`max-width: 65ch`). `[E4]`
- Contraste: ≥ 4.5:1 texto normal, ≥ 3:1 texto grande y
  componentes de interfaz. `[E1][WCAG-2.2]`
- Interlineado: 1.6–1.75 en cuerpo, 1.0–1.15 en títulos.
- Cuerpo ≥ 16 px en móvil (evita el zoom automático de
  iOS en campos). Etiquetas ≥ 13 px. `[E4]`
- Unidades relativas (`rem`), que respetan el tamaño que
  eligió el usuario.
- Fuentes: `font-display: swap`, `preconnect`, máximo 4
  pesos por familia.
- Nunca texto atenuado para información crítica.

## 5. Acciones (CTA) y formularios

- **Una acción primaria por sección.** La secundaria,
  visualmente subordinada.
- Jerarquía: primaria con fondo sólido; secundaria con
  borde; terciaria como enlace.
- **El texto dice qué pasa:** "Descargar factura", no
  "Enviar" ni "Ver más".
- Respuesta al pasar el cursor en 150–200 ms.
- La acción principal, visible sin desplazarse.

Formularios:

- Etiqueta visible y asociada a cada campo; el
  placeholder no es etiqueta.
- Error junto al campo, en texto, diciendo cómo
  arreglarlo. Conservar lo ya escrito.
- No pedir dos veces el mismo dato en un proceso
  (criterio 3.3.7). `[E1][WCAG-2.2]`
- Login sin pruebas cognitivas: permitir pegar y
  gestores de contraseñas (criterio 3.3.8).
  `[E1][WCAG-2.2]`
- `autocomplete` y `inputmode` correctos.
- Confirmación antes de acciones destructivas y, mejor,
  opción de deshacer.
- Estados de carga, vacío y error diseñados; no solo el
  caso feliz.

Guía clásica aplicable: las ocho reglas de oro de
Shneiderman. En un rediseño guiado por ellas, el éxito
completo en tareas pasó de 64.24 % a 90.48 % y el SUS de
76 a 88.97. `[E2][SAKSONO-2024]`

## 6. Confianza

- **Cifras concretas** en vez de afirmaciones vagas
  ("4 proyectos · 140+ tests").
- **Evidencia enlazada**: repositorio, demo, documento.
- Enlaces externos con
  `target="_blank" rel="noopener noreferrer"`.
- Contacto visible y funcional (`mailto:`, `tel:`).
- Precios, plazos y condiciones claros antes de pedir
  datos.
- En portafolios: foto real y señal de disponibilidad en
  el primer pantallazo. `[E4]`

## 7. Móvil primero

En un estudio de caso, el 72.2 % de los usuarios prefería
el móvil y el rediseño centrado en el usuario subió el
éxito en tareas de 65 % a 91.7 %. `[E2][ANDRYANTO-2024]`

- Diseñar primero a 375 px de ancho.
- Puntos de corte de partida: < 640, 640–1023, ≥ 1024.
- **Objetivo táctil:** mínimo normativo 24 × 24 px
  (criterio 2.5.8, AA); objetivo recomendado 44 × 44 px.
  Separación ≥ 8 px. `[E1][WCAG-2.2]`
- Toda función de arrastrar tiene alternativa con un
  toque (criterio 2.5.7). `[E1][WCAG-2.2]`
- Rejillas que colapsan solas:

```css
grid-template-columns:
  repeat(auto-fit, minmax(280px, 1fr));
```

- `overflow-wrap: anywhere` en correos, URLs y palabras
  largas. Nada debe forzar desplazamiento horizontal.
- Tablas anchas: convertir en tarjetas o permitir
  desplazamiento solo dentro de la tabla.
- Imágenes con `width` y `height` explícitos.
  `loading="lazy"` solo bajo el pliegue.

## 8. Consistencia del sistema de diseño

La consistencia es un principio heurístico de usabilidad;
los problemas se clasifican por severidad de 0 a 4.
`[E2][PRADANA-2022]`

- **Tokens en variables CSS** para color, radio, sombra,
  espaciado y tipografía. No escribir valores sueltos.
- **Escala de espaciado única:** 4, 8, 12, 16, 24, 32,
  48, 64.
- **Mismo tipo de componente, mismo estilo** en todo el
  sitio.
- **Tema oscuro coherente:** no meter fondos claros;
  para destacar, tinte de acento al 3–8 %.
- **Movimiento coherente:** misma curva; 150–200 ms en
  microinteracciones, 400–700 ms en entradas.
- **Respetar `prefers-reduced-motion`** y
  `prefers-color-scheme`.

```css
@media (prefers-reduced-motion: reduce) {
  * {
    animation: none !important;
    transition: none !important;
  }
}
```

## 9. Accesibilidad (WCAG 2.2 nivel AA)

Objetivo mínimo de todo proyecto. `[E1][WCAG-2.2]`

**Estructura**

- HTML semántico: `header`, `nav`, `main`, `footer`,
  `section`, `article`, `button`, `a`.
- Un solo `h1`; niveles sin saltos.
- `lang` en `<html>`.
- El orden del DOM es el orden de lectura.

**Teclado**

- Todo se puede operar con teclado. Sin trampas de foco.
- Foco siempre visible y nunca tapado por una cabecera
  fija.
- Modales: atrapan el foco, cierran con Esc y lo
  devuelven al origen.

**Contenido**

- `alt` descriptivo en imágenes informativas; `alt=""`
  en decorativas. Nunca omitirlo.
- Nombre accesible en botones de solo icono.
- Subtítulos en vídeo.
- ARIA solo cuando no hay elemento nativo. Un `button`
  real antes que un `div` con rol.

**Criterios nuevos de la 2.2 que más se incumplen**

| Criterio | Nivel | Exige |
|---|---|---|
| 2.4.11 Foco no oculto | AA | El foco no queda tapado del todo |
| 2.5.7 Arrastre | AA | Alternativa sin arrastrar |
| 2.5.8 Tamaño del objetivo | AA | ≥ 24 × 24 px |
| 3.2.6 Ayuda consistente | A | Misma posición entre páginas |
| 3.3.7 Entrada redundante | A | No pedir lo mismo dos veces |
| 3.3.8 Autenticación accesible | AA | Sin prueba cognitiva obligatoria |

Comprobación: axe o Lighthouse en CI, más una pasada
manual con teclado y con lector de pantalla. Las
herramientas automáticas no lo detectan todo.

## 10. Rendimiento percibido

Core Web Vitals, medidos en el percentil 75 de usuarios
reales. `[E1][CWV]`

| Métrica | Bueno | Malo |
|---|---|---|
| LCP (carga) | ≤ 2.5 s | > 4 s |
| INP (respuesta) | ≤ 200 ms | > 500 ms |
| CLS (estabilidad) | ≤ 0.1 | > 0.25 |

Cómo llegar:

- **LCP:** imagen principal optimizada y con
  `fetchpriority="high"`; sin `lazy` en ella; CSS
  crítico; servidor rápido.
- **INP:** poco JavaScript en el hilo principal; partir
  tareas largas; no bloquear en manejadores de eventos.
- **CLS:** dimensiones reservadas para imágenes, anuncios
  y contenido que llega tarde.
- Presupuesto de JavaScript por ruta; carga diferida de
  lo que no se ve.
- Formatos modernos de imagen (AVIF, WebP) y tamaños
  adaptados con `srcset`.

Usabilidad, rendimiento y satisfacción deben medirse
juntos: un benchmarking de 50 aplicaciones mostró que los
sectores con mejor tiempo de carga también puntuaban
mejor en éxito de tareas y satisfacción (entretenimiento
y comercio electrónico arriba; finanzas y educación con
más margen de mejora). `[E2][LUKKA-2025]`

## 11. SEO técnico y metadatos

- `<title>` único y descriptivo por página.
- `<meta name="description">` de 150–160 caracteres.
- Open Graph y Twitter Card completos.
- Datos estructurados JSON-LD del tipo que corresponda
  (`Person`, `Organization`, `Product`…).
- URL canónica, `sitemap.xml`, `robots.txt`.
- Contenido principal en el HTML inicial, no solo tras
  ejecutar JavaScript.

## 12. Método: diseño centrado en el usuario

Ciclo de cuatro pasos `[E2][ANDRYANTO-2024]`:

1. Entender el contexto de uso.
2. Especificar las necesidades del usuario.
3. Diseñar la solución.
4. Evaluar con usuarios y repetir.

Evaluación de bajo coste:

- **Heurística** con 3 evaluadores y severidad 0–4.
  `[E2][PRADANA-2022]`
- **Prueba de usabilidad** con 5 usuarios por ronda. `[E4]`
- **SUS** tras la prueba (≥ 68 aceptable, ≥ 80 bueno).
- Medir: éxito en la tarea, tiempo, errores.

Involucrar al usuario en el proceso mejora la
satisfacción con el sistema. `[E2][ASHFIYAENI-2024]`

## 13. Frontend con IA

- Dar al agente una referencia visual (captura o diseño)
  y pedirle que capture el resultado, lo compare y liste
  diferencias. `[E3][CC-BP]`
- Verificar en navegador real a 375 px y en escritorio.
- Exigir que use los tokens existentes; el código
  generado tiende a meter valores sueltos y a duplicar
  componentes.
- Pedir accesibilidad de forma explícita: no llega sola.
- El código generado falla mucho en XSS (86 % en una
  evaluación amplia): revisar todo punto donde se pinte
  contenido del usuario. `[E3][VERACODE-2025]`

## 14. Prompt de arranque para tareas de interfaz

```
Aplica docs/directrices/07_uxui_frontend.md.
Prioridad: accesibilidad WCAG 2.2 AA, carga
cognitiva, jerarquía, móvil primero.
Usa los tokens CSS existentes; no añadas
valores sueltos ni dependencias nuevas.
Al terminar: captura a 375 px y a 1280 px,
recorre la página con teclado y lista lo que
no cumple.
```
