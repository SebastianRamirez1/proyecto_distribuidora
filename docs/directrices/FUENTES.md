---
titulo: Fuentes y estado de verificación
dominio: trazabilidad
cuando_usar: para saber de dónde sale una regla y cuánto fiarse
version: 2.0
fecha: 2026-11-10
---

# Fuentes

## 1. Qué significa "verificada" aquí

Comprobación hecha el 10 de noviembre de 2026.

| Marca | Significa |
|---|---|
| ✔ | Leí la fuente original o su página oficial |
| ◐ | Leí una fuente secundaria que la reporta |
| ○ | Conocimiento consolidado; no la releí hoy |

Límites que conviene tener presentes:

- Verificar que una fuente dice algo no la hace
  infalible. Un informe de proveedor tiene interés
  comercial; un estudio pequeño no generaliza.
- Las cifras llevan su contexto (muestra, fecha, modelo
  probado). No sacarlas de él.
- Lo marcado ○ es práctica estándar que conozco bien,
  pero no lo contrasté contra el documento hoy.

Niveles de evidencia usados en las reglas:

| Etiqueta | Tipo de fuente |
|---|---|
| `E1` | Norma, estándar o ley |
| `E2` | Revisado por pares o experimento controlado |
| `E3` | Informe de industria, documentación de fabricante, tesis o preprint |
| `E4` | Convención de oficio o experiencia propia |

## 2. Fuentes nuevas (investigadas para la v2)

### 2.1 Desarrollo con IA

**[DORA-2025]** ✔ · E3
DORA, *State of AI-assisted Software Development* (2025).
Casi 5 000 encuestados. Lista de las siete capacidades
leída en fuente secundaria (◐).
https://cloud.google.com/blog/products/ai-machine-learning/announcing-the-2025-dora-report

**[DORA-ROI-2026]** ◐ · E3
DORA, *The ROI of AI-Assisted Software Development*
(2026.01). Leído a través de InfoQ, 11 may. 2026.
https://www.infoq.com/news/2026/05/dora-roi-ai-assisted-dev-report/
Original: https://dora.dev/ai/roi/report/

**[DORA-TBD]** ✔ · E3
DORA, capacidad *Trunk-based development*.
https://dora.dev/capabilities/trunk-based-development/

**[METR-2025]** ◐ · E2
METR, estudio controlado con 16 desarrolladores y 246
tareas (jul. 2025). Leído vía InfoWorld; el intervalo de
confianza lo confirma la propia METR en su nota de 2026.
https://metr.org/blog/2025-07-10-early-2025-ai-experienced-os-dev-study/

**[METR-2026]** ✔ · E3
METR, *We are Changing our Developer Productivity
Experiment Design* (24 feb. 2026).
https://metr.org/blog/2026-02-24-uplift-update/

**[PENG-2023]** ✔ · E2
Peng, Kalliamvakou, Cihon, Demirer. *The Impact of AI on
Developer Productivity: Evidence from GitHub Copilot*.
arXiv:2302.06590.
https://www.microsoft.com/en-us/research/publication/the-impact-of-ai-on-developer-productivity-evidence-from-github-copilot

**[CUI]** ✔ · E2
Cui, Demirer, Jaffe, Musolff, Peng, Salz. *The Effects of
Generative AI on High-Skilled Work: Evidence from Three
Field Experiments with Software Developers*. 4 867
desarrolladores. Página de Microsoft Research.

**[PERRY-2023]** ✔ · E2
Perry, Srivastava, Kumar, Boneh. *Do Users Write More
Insecure Code with AI Assistants?* ACM CCS 2023.
DOI 10.1145/3576915.3623157 · arXiv:2211.03622

**[VERACODE-2025]** ✔ · E3
Veracode, *2025 GenAI Code Security Report* (30 jul.
2025). 80 tareas, más de 100 modelos. Es un proveedor de
seguridad: leer con esa lente.
https://www.veracode.com/press-release/ai-generated-code-poses-major-security-risks-in-nearly-half-of-all-development-tasks-veracode-research-reveals/

**[SPRACKLEN-2025]** ✔ · E2
Spracklen et al. *We Have a Package for You! A
Comprehensive Analysis of Package Hallucinations by Code
Generating LLMs*. USENIX Security 2025.
https://www.usenix.org/conference/usenixsecurity25/presentation/spracklen

**[SHUKLA-2025]** ✔ · E2
Shukla, Joshi, Syed. *Security Degradation in Iterative
AI Code Generation*. IEEE-ISTAS 2025. arXiv:2506.11022.
Límites: un solo modelo, C y Java, sin intervención
humana (peor caso).

**[SAKIB-2026]** ✔ · E3
Sakib, Banik, Jadliwala. *Trust but Verify? Uncovering
the Security Debt of Autonomous Coding Agents*.
arXiv:2607.12428 (jul. 2026). Preprint. Mide "malos
olores", no vulnerabilidades confirmadas.

**[GITCLEAR-2025]** ◐ · E3
GitClear, informe de calidad de código 2025 (211 M de
líneas). Leído vía DevClass, 20 feb. 2025.
https://devclass.com/2025/02/20/ai-is-eroding-code-quality-states-new-in-depth-report/

**[SO-2026]** ✔ · E3
Stack Overflow, *2026 Developer Survey* (6 oct. 2026).
https://stackoverflow.blog/2026/10/06/the-results-of-the-2026-developer-survey-are-here/

**[ANTHROPIC-CE]** ✔ · E3
Anthropic, *Effective context engineering for AI agents*
(29 sept. 2025).
https://www.anthropic.com/engineering/effective-context-engineering-for-ai-agents

**[ANTHROPIC-BEA]** ✔ · E3
Anthropic, *Building effective agents* (19 dic. 2024).
https://www.anthropic.com/research/building-effective-agents

**[CC-BP]** ✔ · E3
Anthropic, *Best practices for Claude Code*
(documentación, leída el 10 nov. 2026).
https://code.claude.com/docs/en/best-practices

**[ANTHROPIC-CR]** ◐ · E3
Anthropic, *Contextual Retrieval* (sept. 2024). Cifras
leídas vía Maginative.
https://www.maginative.com/article/anthropics-contextual-retrieval-technique-enhances-rag-accuracy-by-67

**[AAIF-2025]** ✔ · E3
Anuncio de la Agentic AI Foundation y donación de
AGENTS.md, MCP y goose (9 dic. 2025).
https://openai.com/index/agentic-ai-foundation/

**[SPECKIT-2025]** ◐ · E3
GitHub Spec Kit, desarrollo guiado por especificación.
Leído vía Visual Studio Magazine, 3 sept. 2025.
https://visualstudiomagazine.com/articles/2025/09/03/github-open-sources-kit-for-spec-driven-ai-development.aspx

**[WILLISON-2025]** ✔ · E3
S. Willison, *The lethal trifecta for AI agents*
(16 jun. 2025).
https://simonwillison.net/2025/Jun/16/the-lethal-trifecta/

**[MCP-SEC]** ✔ · E1
Model Context Protocol, *Security Best Practices*
(especificación 2025-11-25).
https://modelcontextprotocol.io/specification/2025-11-25/basic/security_best_practices

### 2.2 Seguridad

**[OWASP-2025]** ✔ · E1
OWASP Top 10:2025. Nombres de las diez categorías
leídos en el sitio oficial.
https://owasp.org/Top10/2025/

**[OWASP-LLM-2026]** ◐ · E1
OWASP GenAI, *LLM Top 10 2026* (4 ago. 2026). La página
del proyecto confirma que 2026 es la edición vigente
(✔); la lista la leí en dos fuentes secundarias que
coinciden (◐).
https://owasp.github.io/www-project-top-10-for-large-language-model-applications/
https://genai.owasp.org/resource/owasp-genai-llm-top-10-2026/

**[OWASP-ASI-2026]** ◐ · E1
OWASP, *Top 10 for Agentic Applications* (dic. 2025).
Leído vía Giskard, 18 dic. 2025.
https://www.giskard.ai/knowledge/owasp-top-10-for-agentic-application-2026

**[OWASP-API-2023]** ○ · E1
OWASP API Security Top 10:2023.
https://owasp.org/API-Security/

**[SSDF]** ✔ · E1
NIST SP 800-218 v1.1 (final, 3 feb. 2022); Rev. 1 / v1.2
(borrador, 17 dic. 2025); SP 800-218A (final, 26 jul.
2024).
https://csrc.nist.gov/projects/ssdf/publications

**[SLSA-1.2]** ✔ · E1
SLSA v1.2 (24 nov. 2025), añade la pista Source. La
descripción de los niveles Build L0–L3 es ○.
https://slsa.dev/blog/2025/11/announce-slsa-v1.2

**[UNIT42-NPM-2026]** ✔ · E3
Palo Alto Unit 42, *The npm Threat Landscape* (act.
15 jul. 2026). Cronología de incidentes y mitigaciones.
https://unit42.paloaltonetworks.com/monitoring-npm-supply-chain-attacks/

**[CHAINDROP-2026]** ✔ · E3
BleepingComputer, *Massive ChainDrop npm supply-chain
attack* (4 ago. 2026). El recuento varía por fuente
(868 según Aikido; más de 1 300 según el artículo).
https://www.bleepingcomputer.com/news/security/massive-chaindrop-npm-supply-chain-attack-infects-hundreds-of-packages/

**[RFC9700]** ✔ · E1
IETF, *Best Current Practice for OAuth 2.0 Security*
(BCP 240, ene. 2025).
https://www.rfc-editor.org/info/rfc9700

**[RFC9457]** ◐ · E1
IETF, *Problem Details for HTTP APIs* (jul. 2023).
https://www.rfc-editor.org/rfc/rfc9457.html

**[NIST-63B-4]** ◐ · E1
NIST SP 800-63B Rev. 4 (ago. 2025). Requisitos de
contraseñas leídos vía Enzoic.
https://www.enzoic.com/blog/nist-sp-800-63b-rev4/
Original: https://pages.nist.gov/800-63-4/sp800-63b.html

**[LEY-1581]** ✔ · E1
Colombia, Ley Estatutaria 1581 de 2012 (arts. 4, 5, 8,
9, 17).
https://normativa.colpensiones.gov.co/colpensiones/compilacion/docs/ley_1581_2012.htm

### 2.3 Calidad, arquitectura y frontend

**[ISO-25010-2023]** ◐ · E1
ISO/IEC 25010:2023. La norma es de pago; las nueve
características y los cambios los leí en arc42.
https://quality.arc42.org/standards/iso-25010
https://quality.arc42.org/articles/iso-25010-update-2023

**[PETROVIC-2021]** ✔ · E2
Petrović, Ivanković, Fraser, Just. *Does mutation
testing improve testing practices?* ICSE 2021.
arXiv:2103.07189

**[MM-SLR-2025]** ✔ · E2
*Modular Monolith Architecture in Cloud Environments: A
Systematic Literature Review* (2025). 15 estudios
primarios. El registro que leí no muestra autores ni
revista.
https://core.ac.uk/outputs/673183427

**[WCAG-2.2]** ✔ · E1
W3C, *What's New in WCAG 2.2*.
https://www.w3.org/WAI/standards-guidelines/wcag/new-in-22/

**[CWV]** ✔ · E1
web.dev, *How the Core Web Vitals metrics thresholds
were defined*.
https://web.dev/articles/defining-core-web-vitals-thresholds

## 3. Corpus de la carpeta `Recursos`

### 3.1 `libros arquitectura/`

**[ORTEGA-2026]** · E2 — Ortega Ovalle, M. T.
*Arquitecturas de Software Basadas en Datos y
Automatización Inteligente*. Universidad de Panamá.

**[VALDES]** · E3 — Valdes Vargas, A. A. *Arquitectura de
software y diseño basado en componentes*. Ensayo de
doctorado, UDAVINCI. Sin revista ni fecha en el PDF.

**[GONCALVES-2025]** · E3 — Goncalves Vergara, S.;
Burgos Méndez, D. *Inteligencia Artificial Generativa
para Arquitectura de Software*. Proyecto de grado,
Universidad de los Andes, mayo 2025.

**[ZAVALA-2025]** · E3 — Zavala Toronjo, G. *Arquitectura
e Implementación de un Ecosistema CI/CD*. Trabajo final
de grado, EPSEM, curso 2024/2025.

**[RICHARDS-FORD-2020]** · E4 — Richards, M.; Ford, N.
*Fundamentals of Software Architecture*. O'Reilly, 2020.
Libro con derechos de autor (el archivo es una
traducción automática): solo se usan ideas generales.

### 3.2 `libros QA/`

**[NEELAPU-2025]** · E2 (débil) — Neelapu, M. *Impact of
Automation in Software Testing on Defect Discovery
Rates*. J. Math. & Computer Applications, 2025. Las
cifras +50 % y −60 % son de un solo proyecto.

**[PITCHIKALA-2024]** · E2 — Pitchikala, K. M. *Selecting
Effective Metrics for Evaluating and Measuring Software
Application Performance*. IJSR.

**[SAEED-2024]** · E2 — Saeed, Z.; Abbas, A. S.
*Evaluating Software Quality Metrics…* Ingénierie des
Systèmes d'Information 29(4), 2024. Revisión de 70
trabajos (2009–2023).

**[SALOMON-2022]** · E2 — Salomón, Duque, Montaña, Tenés.
*Towards automatic evaluation of the Quality-in-Use in
context-aware software systems*. J. Ambient Intell.
Human. Comput. 14, 2023.

**[OLSINA]** · E2 — Olsina, Papa, Molina. *How to Measure
and Evaluate Web Applications in a Consistent Way*.
Cap. 13, Springer. El PDF solo trae 2 páginas.

**[HUSSAIN-2025]** · E2 — Hussain, Yow, Gori. *Leveraging
an Enhanced CodeBERT-Based Model for Multiclass Software
Defect Prediction*. IEEE Access, 2025.

**[PRYKHODKO-2025]** · E2 — Prykhodko, A. S.; Malakhov,
E. V. Modelo de evaluación de calidad de aplicaciones
web PHP con métricas RFC, CBO y WMC. Central Ukrainian
Scientific Bulletin, 2025.

Sin uso en las reglas (fuera de alcance general):

- Foss, Couckuyt, Baruta, Mossoux. *Automated Software
  Defect Detection and Identification in Vehicular
  Embedded Systems* (`8770500.pdf`).
- Sicilia, García Barriocanal, Calvo. *An inquiry-based
  method for Choquet integral-based aggregation of
  interface usability parameters*. Kybernetika 39(5),
  2003 (`paper.pdf`, escaneado sin capa de texto).

Nota: el brief de QA de la v1 citaba a Giamattei et al.
(2024); ese PDF no está en la carpeta.

### 3.3 `libros uxui/`

**[BALASM-2025]** · E2 — Balasm et al. *Cognitive Load
Optimization in User Interface Design for Info
Services*. IJISS 15(2), 2025.

**[DAREJEH-2024]** · E3 — Darejeh, Marcus, Mohammadi,
Sweller. *A critical analysis of cognitive load
measurement methods…* Preprint arXiv:2402.11820.
Revisión de 76 artículos.

**[FAUDZI-2024]** · E2 — Faudzi et al. *User interface
design in mobile learning applications…* Heliyon 10,
2024.

**[SALYHA-2025]** · E2 — Salyha, P. *Interface Design
Based on Cognitive Load Theory*. Demiurge 8(2), 2025.

**[ZAKI-2021]** · E2 — Zaki, T.; Islam, M. N.
*Neurological and physiological measures to evaluate the
usability and UX of information systems*. Computer
Science Review 40, 2021. No respalda las citas que la v1
le atribuía (ver §6); no se usa en reglas.

**[LUKKA-2025]** · E2 (débil) — Lukka, B. K. *Enhancing
User Experience in Web Applications: A Benchmarking-
Based Optimization Study*. IRJMETS, abr. 2025.

**[ASHFIYAENI-2024]** · E2 — Ashfiyaeni, Agustin, Zein.
*User Interface Optimization Using Human Centered
Design…* NASET Journal 4(1), 2024.

**[PRADANA-2022]** · E2 — Pradana, Sabariah, Adrian.
*User Interface Design Improvement and Usability
Evaluation… Using User-centered Design*. JoSYC 3(4),
2022.

**[ANDRYANTO-2024]** · E2 — Andryanto, L. N.
*User-Centered Design pada Pengembangan Interface Web…*
Uranus 2(4), 2024. 36 participantes.

**[SAKSONO-2024]** · E2 — Saksono et al. *Usability
Evaluation and Interface Design Improvement for the
Maxim Application…* Jurnal Sistem Informasi 20(1), 2024.

Leídos y coherentes con las reglas, sin cita directa:

- Iqbal et al. *Usability and optimization of online
  apps in user's context*. PeerJ Computer Science, 2024.
- Mistry, A.; Rajan, R. A. P. *Evaluation of web
  applications based on UX parameters*. IJECE 9(4), 2019.
  El archivo tiene extensión `.crdownload` (descarga sin
  terminar de renombrar); conviene volver a bajarlo.
- Pérez Maldonado, T. V. *Diseño de Interfaces de Usuario
  Centrado en el Usuario*. VICTEC, 2023.

Sobre la calidad del corpus: varias revistas (IRJMETS,
IJSR, J. Math. & Computer Applications) tienen revisión
ligera. Sus resultados sirven como indicio, no como
prueba. Las más sólidas del lote son IEEE Access,
Heliyon, Computer Science Review, PeerJ CS y el capítulo
de Springer.

## 4. Briefs propios integrados

- `GIT_WORKFLOW_EMPRESARIAL.md` → `03_git_y_cicd.md`,
  `04_qa_testing.md` §9.
- `QA-Directrices_Brief_v1.md` → `04_qa_testing.md`.
- `Seguridad-Directrices_Brief_v1.md` → `05_seguridad.md`,
  `06_ia_en_el_producto.md`.
- `DIRECTRICES_UXUI_FRONTEND.md` → `07_uxui_frontend.md`.
- `DIRECTRICES_INGENIERIA.md` (v1) → reemplazado por
  este directorio.

## 5. Referencias de práctica estándar (○)

No releídas hoy; respaldan reglas marcadas `[E4]`.

- DORA, las cinco métricas de entrega de software
  (incluida la tasa de retrabajo).
- Google, *Site Reliability Engineering* (SLI, SLO,
  presupuesto de error).
- OpenTelemetry, especificación.
- *The Twelve-Factor App*.
- OWASP ASVS y OWASP Cheat Sheet Series.
- FIRST, CVSS v4.0.
- Microsoft, STRIDE.
- Documentación de GitHub sobre endurecimiento de
  Actions.
- Shneiderman, ocho reglas de oro; Nielsen, diez
  heurísticas.
- Brooke, System Usability Scale.
- Conventional Commits 1.0.

## 6. Datos de la v1 corregidos o retirados

| Dato en la v1 | Qué pasó |
|---|---|
| ISO 25010 con 8 características | Corregido a 9 (ed. 2023) |
| SLSA "de 4 niveles" | Corregido: Build L0–L3 + pista Source |
| OWASP LLM Top 10 "2025" | Actualizado a la ed. 2026 |
| Táctil 44 px como mínimo | 24 px es el mínimo AA; 44 px, recomendado |
| "UX sube conversión hasta 400 %" | Retirado: el paper cita a "Forrester (2023)" sin referencia comprobable |
| "Primera impresión en < 50 ms" y "patrones F y Z" atribuidos a Zaki & Islam | Retirado: no aparecen en ese artículo |
| "Inconsistencia = severidad 3–4" atribuido a Pradana 2022 | Retirado: el artículo reporta severidad ≤ 2 tras el rediseño |
| Umbrales (cobertura 70–80 %, < 2 s, 99.5 %, < 1 %) atribuidos a papers | Se mantienen, marcados como convención `E4` |
| Puntuaciones 85.1 vs 72.0 por sector | No confirmadas; se cita solo el hallazgo cualitativo |
| Cifras de ataques de 2025 (Shai-Hulud, GhostAction, Sonatype) | No reverificadas; sustituidas por incidentes de 2026 leídos en fuente |
| "175 000 CVE y 248 CWE" (OWASP 2025) | No verificado; retirado |

## 7. Qué vigilar para la próxima revisión

- Versión final de NIST SSDF 1.2.
- Informe DORA anual siguiente.
- Rediseño del estudio de productividad de METR.
- Avance de WCAG 3.
- Nuevas oleadas en la cadena de suministro de npm y
  PyPI.
- Cambios en `AGENTS.md` y en la especificación de MCP.
