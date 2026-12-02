---
titulo: IA dentro del producto (LLM, RAG, agentes)
dominio: diseño y seguridad de funciones con modelos de lenguaje
cuando_usar: al añadir un chatbot, RAG, clasificación o un agente a una app
version: 2.0
fecha: 2026-11-10
---

# 06 · IA en el producto

Este archivo trata de construir software que **usa** un
modelo. Trabajar **con** un agente para programar está en
`01_desarrollo_con_ia.md`.

## 1. Primero: ¿hace falta un modelo?

Usar un LLM cuando la entrada es lenguaje o es ambigua y
un error ocasional es tolerable o revisable. No usarlo
para cálculos, reglas de negocio deterministas, permisos
ni nada que se resuelva con código normal.

Escalera de complejidad. Subir solo si el peldaño
anterior no alcanza `[E3][ANTHROPIC-BEA]`:

1. Una llamada con buen prompt y ejemplos.
2. Una llamada con recuperación de contexto (RAG).
3. Flujo: varias llamadas por un camino fijo en código.
4. Agente: el modelo decide sus pasos y herramientas.

Los sistemas agénticos cambian latencia y coste por
rendimiento. Para muchas aplicaciones, optimizar una sola
llamada es suficiente.

## 2. Patrones de flujo

`[E3][ANTHROPIC-BEA]`

| Patrón | Cuándo |
|---|---|
| Encadenado | La tarea se parte en pasos fijos |
| Enrutado | Entradas de tipos distintos que se tratan aparte |
| Paralelización | Subtareas independientes, o votación |
| Orquestador–trabajadores | No se sabe de antemano qué subtareas habrá |
| Evaluador–optimizador | Hay criterio claro y refinar aporta |

Tres principios para agentes: simplicidad, transparencia
(mostrar el plan) e interfaz agente–herramienta cuidada.

**Diseño de herramientas**

- Poner tanto esfuerzo en la interfaz del modelo como en
  la del usuario.
- Nombre y descripción que no dejen duda; incluir
  ejemplo, casos borde y formato de entrada.
- Pocas herramientas, sin solapamiento. Si un ingeniero
  duda cuál usar, el modelo también. `[E3][ANTHROPIC-CE]`
- A prueba de errores: por ejemplo, exigir rutas
  absolutas eliminó una clase entera de fallos.
- Respuestas compactas; no devolver 10 000 filas.

Multi-agente: un rol por nodo, un supervisor que enruta,
un nodo que consolida, y un identificador de hilo para
trazabilidad. `[E3][GONCALVES-2025]` Cada subagente
devuelve un resumen corto, no su contexto entero.
`[E3][ANTHROPIC-CE]`

## 3. RAG: cuándo y cómo

### 3.1 ¿Necesito un vector store?

| Situación | Solución |
|---|---|
| Reglas fijas que deben aplicarse siempre | Archivo de contexto (como este directorio) |
| Corpus pequeño que cabe en el contexto | Meterlo entero, con caché de prompt |
| Corpus grande, cambiante o por similitud | RAG |
| Datos estructurados | Consulta SQL o herramienta, no embeddings |

Regla: lo más simple que funcione. `[E3][ANTHROPIC-CE]`

Este directorio aplica la primera fila: un índice que
enruta y archivos que se cargan bajo demanda. El archivo
`rag_chunks.jsonl` existe para el día en que el corpus
crezca.

### 3.2 Si es RAG, hacerlo bien

**Troceado**

- Partir por estructura (título, sección), no por número
  fijo de caracteres.
- Cada trozo debe entenderse solo. Añadirle delante una
  frase de contexto ("Documento X, sección Y, trata
  de…") antes de indexarlo.
- Guardar metadatos: fuente, sección, fecha, versión.

**Recuperación**

- Híbrida: embeddings + búsqueda léxica (BM25). Lo
  léxico acierta con códigos, nombres y términos exactos.
- Re-ranking de los candidatos antes de pasarlos al
  modelo.

Efecto medido por Anthropic (sept. 2024) sobre la tasa de
recuperaciones fallidas: −35 % con embeddings
contextuales, −49 % sumando BM25 contextual, hasta −67 %
añadiendo re-ranking. `[E3][ANTHROPIC-CR]`

**Generación**

- Instrucción explícita: responder solo con lo
  recuperado y decir "no lo sé" si no está.
- Citar la fuente de cada afirmación. El 93 % de los
  desarrolladores exige atribución para confiar.
  `[E3][SO-2026]`
- Separar con delimitadores claros las instrucciones del
  contenido recuperado.

**Mantenimiento**

- Reindexar cuando cambia el documento; borrar lo
  obsoleto.
- Control de acceso en la recuperación: un usuario no
  debe recuperar trozos de documentos que no puede ver.

## 4. Ingeniería de contexto para la app

`[E3][ANTHROPIC-CE]`

- El prompt de sistema a la "altitud correcta": ni
  lógica rígida tipo if-else, ni vaguedades.
- Empezar con un prompt mínimo y añadir solo lo que
  corrige fallos observados.
- Secciones con encabezados o etiquetas.
- Pocos ejemplos, variados y representativos.
- Conversaciones largas: compactar (resumir y seguir) y
  limpiar resultados viejos de herramientas.
- Memoria persistente en almacenamiento externo, no en
  el contexto.

## 5. OWASP Top 10 para LLM — edición 2026

Publicada el 4 de agosto de 2026. `[E1][OWASP-LLM-2026]`

| # | Riesgo | Defensa principal |
|---|---|---|
| LLM01 | Inyección de prompt | Separar datos de instrucciones; limitar lo que el modelo puede hacer |
| LLM02 | Divulgación de información sensible | No dar al modelo lo que no debe salir; filtrar salida |
| LLM03 | Agencia excesiva | Mínimo privilegio; confirmación humana |
| LLM04 | Cadena de suministro | Modelos y plugins de origen verificado |
| LLM05 | Envenenamiento de datos y modelo | Controlar qué entra al índice y al ajuste |
| LLM06 | Consumo sin límite | Topes de tokens, de pasos y de gasto |
| LLM07 | Desinformación | Citar fuentes; verificación; "no lo sé" |
| LLM08 | Exposición de contexto oculto | Nada secreto en el prompt de sistema |
| LLM09 | Debilidades de vectores y embeddings | Control de acceso en el índice |
| LLM10 | Manejo incorrecto de la salida | Tratar la salida como entrada no confiable |

Cambios frente a 2025: Agencia excesiva sube del 6.º al
3.º; Consumo sin límite del 10.º al 6.º; "Fuga del prompt
de sistema" pasa a llamarse "Exposición de contexto
oculto"; Manejo de la salida baja al 10.º aunque amplía
su alcance.

## 6. OWASP Top 10 para aplicaciones agénticas

Diciembre de 2025. `[E1][OWASP-ASI-2026]`

| # | Riesgo |
|---|---|
| ASI01 | Secuestro del objetivo del agente |
| ASI02 | Uso indebido de herramientas |
| ASI03 | Abuso de identidad y privilegios |
| ASI04 | Cadena de suministro agéntica |
| ASI05 | Ejecución de código inesperada |
| ASI06 | Envenenamiento de memoria y contexto |
| ASI07 | Comunicación insegura entre agentes |
| ASI08 | Fallos en cascada |
| ASI09 | Explotación de la confianza humano–agente |
| ASI10 | Agentes fuera de control |

## 7. Reglas de seguridad para funciones con LLM

**NO NEGOCIABLES**

1. **La salida del modelo es entrada no confiable.**
   Validarla con esquema antes de usarla. Nunca pasarla
   directa a SQL, a una shell, a `eval` ni a HTML sin
   codificar.
2. **El modelo no decide permisos.** La autorización la
   hace el código, con la identidad del usuario, en cada
   llamada a herramienta.
3. **No juntar la tríada letal** en un mismo agente:
   datos privados + contenido no confiable + salida al
   exterior. `[E3][WILLISON-2025]`
4. **Nada secreto en el prompt.** Dar por hecho que el
   usuario puede verlo entero.
5. **Topes duros**: tokens por petición, pasos por
   tarea, peticiones por usuario y gasto diario. Alerta
   al acercarse.
6. **Humano en el circuito** para toda acción con efecto
   externo o irreversible: pagar, enviar, borrar,
   publicar.

**Inyección de prompt**: no existe filtro fiable. La
defensa es de arquitectura: reducir lo que el modelo
puede hacer después de leer contenido no confiable.

- Marcar el contenido externo como datos, con
  delimitadores, y decirlo en el prompt.
- Herramientas de solo lectura por defecto.
- Sin enlaces ni imágenes hacia dominios arbitrarios en
  la respuesta (canal clásico de exfiltración).
- Lo recuperado por RAG también es contenido no
  confiable.

**Datos**

- Minimizar lo que se envía al proveedor. Quitar datos
  personales cuando no hagan falta.
- Revisar la política de retención y entrenamiento del
  proveedor.
- Ver `05_seguridad.md` §9 (Ley 1581).

**Servidores MCP propios**: seguir las prácticas de la
especificación (consentimiento por cliente, validación
exacta de `redirect_uri`, no aceptar tokens ajenos,
alcances mínimos, IDs de sesión no predecibles ligados
al usuario). `[E1][MCP-SEC]`

## 8. Evaluación

Los tests clásicos no bastan: la salida no es
determinista.

- **Conjunto de evaluación** propio, con casos reales y
  casos difíciles, versionado en el repo. Empezar con
  20–50 casos. `[E4]`
- **Qué medir**: corrección, fidelidad a las fuentes,
  tasa de "no lo sé" correcta, formato válido, latencia,
  coste por petición.
- **Cómo puntuar**: comprobación por código donde se
  pueda (esquema, coincidencia, presencia de cita);
  juez LLM con rúbrica para lo demás, calibrado contra
  revisión humana de una muestra.
- **Cuándo**: en CI al cambiar prompt, modelo,
  troceado o recuperador. Un cambio de prompt es un
  cambio de código.
- **Casos adversariales**: intentos de inyección, de
  sacar el prompt, de salirse de tema.
- Cada fallo en producción entra al conjunto.

## 9. Operación

- Trazar cada petición: prompt, versión, trozos
  recuperados, herramientas llamadas, tokens, latencia y
  coste. Sin datos personales en claro.
- Fijar la versión del modelo; probar antes de cambiarla.
- Caché de prompt para el contexto estable.
- Modelo pequeño para tareas simples (clasificar,
  enrutar) y grande solo donde aporta.
- Plan de degradación: qué hace la app si el proveedor
  falla o tarda. Tiempo máximo y reintento con espera
  exponencial.
- Streaming en respuestas largas.
- Avisar al usuario de que habla con una IA y dar una
  vía para corregir o reportar.

## 10. Marcos regulatorios

Conocer que existen y revisar si aplican: NIST AI RMF,
NIST SP 800-218A (prácticas seguras para IA generativa,
final jul. 2024) `[E1][SSDF]` y, si hay usuarios en la
Unión Europea, el Reglamento de IA de la UE.
