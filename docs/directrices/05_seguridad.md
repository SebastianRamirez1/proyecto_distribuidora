---
titulo: Seguridad y DevSecOps
dominio: seguridad de aplicación, dependencias, datos
cuando_usar: auth, datos de usuarios, dependencias, despliegue
version: 2.0
fecha: 2026-11-10
---

# 05 · Seguridad

La seguridad es una propiedad del diseño, no una fase.
Un bug lo encuentra QA; una vulnerabilidad la encuentra
un atacante.

## 1. Marcos de referencia

| Marco | Responde a | Estado |
|---|---|---|
| OWASP Top 10:2025 | ¿Qué me va a romper? | Vigente |
| OWASP API Top 10:2023 | ¿Y en mi API? | Vigente |
| OWASP LLM Top 10:2026 | ¿Y si uso modelos? | Ago. 2026 |
| OWASP Agentic Top 10 | ¿Y si uso agentes? | Dic. 2025 |
| NIST SSDF 1.1 | ¿Cómo organizo el proceso? | Final (2022) |
| NIST SSDF 1.2 | Revisión | Borrador (dic. 2025) |
| NIST SP 800-218A | SSDF para IA generativa | Final (jul. 2024) |
| OWASP ASVS | ¿Qué nivel de rigor? | Vigente |
| SLSA 1.2 | ¿De dónde salió el artefacto? | Nov. 2025 |

`[E1][SSDF][SLSA-1.2][OWASP-2025][OWASP-LLM-2026]`

Familias del SSDF: PO preparar la organización, PS
proteger el software, PW producir software seguro, RV
responder a vulnerabilidades.

**Nivel ASVS** a decidir al inicio:

| Nivel | Para |
|---|---|
| 1 | Herramienta interna sin datos personales |
| 2 | App con datos personales o pagos |
| 3 | Salud, finanzas, infraestructura crítica |

## 2. OWASP Top 10:2025

`[E1][OWASP-2025]`

| # | Riesgo | Mitigación esencial |
|---|---|---|
| A01 | Control de acceso roto | Denegar por defecto; autorizar en servidor en cada petición |
| A02 | Mala configuración | Config endurecida; sin cuentas por defecto; cabeceras |
| A03 | Fallos de cadena de suministro | SBOM + SCA + procedencia + fijar versiones |
| A04 | Fallos criptográficos | TLS; cifrado en reposo; algoritmos vigentes |
| A05 | Inyección | Consultas parametrizadas; validar y codificar |
| A06 | Diseño inseguro | Modelado de amenazas antes de construir |
| A07 | Fallos de autenticación | MFA; sesiones robustas; límite de intentos |
| A08 | Fallos de integridad | Firmas; pipeline protegido |
| A09 | Fallos de registro y alerta | Logs suficientes y alertas accionables |
| A10 | Mal manejo de condiciones excepcionales | Fallar cerrado; no filtrar errores |

A03 y A10 son nuevas en 2025.

## 3. Lo no negociable en una app web

**Acceso**

- Autorizar en el servidor, por recurso y por acción.
  Comprobar que el objeto pertenece a quien lo pide (el
  fallo n.º 1 de las API es justo este).
- Denegar por defecto; permitir por lista.
- IDs no adivinables en recursos sensibles.

**Entrada y salida**

- Validar en servidor con esquema (tipo, rango,
  longitud, formato). La validación del cliente es UX.
- SQL siempre parametrizado; nunca concatenar.
- Codificar la salida según el contexto (HTML, atributo,
  URL, JS). No usar `innerHTML` con datos del usuario.
- Subida de archivos: validar tipo real, tamaño, nombre;
  guardar fuera del webroot.

**Sesión y transporte**

- TLS en el 100 % del tráfico, también el interno.
- Cookies `HttpOnly`, `Secure`, `SameSite=Lax` o
  `Strict`; prefijo `__Host-` cuando aplique.
- Tokens con expiración corta y rotación.
- Protección CSRF en toda operación que cambia estado.

**Cabeceras**

```
Content-Security-Policy: default-src 'self'
Strict-Transport-Security: max-age=31536000;
  includeSubDomains
X-Content-Type-Options: nosniff
Referrer-Policy: strict-origin-when-cross-origin
Permissions-Policy: (mínimo necesario)
```

Anti-clickjacking con `frame-ancestors 'none'` en la CSP.

**Abuso**

- Límite de peticiones por IP y por cuenta.
- Límites de tamaño de cuerpo y de paginación.
- Tiempo máximo por petición.

**Errores**

- Fallar cerrado. Mensaje genérico al cliente, detalle
  solo en el log.
- Nunca devolver trazas, SQL ni rutas internas.

**Secretos**

- Fuera del código y del historial. Gestor de secretos o
  variables del entorno de despliegue.
- `.env` en `.gitignore`; commitear `.env.example`.
- Escaneo de secretos en pre-commit y en CI.
- Si un secreto se filtra: rotarlo ya. Borrarlo del
  historial no lo invalida.

## 4. Autenticación

**Contraseñas** `[E1][NIST-63B-4]` (Rev. 4, ago. 2025):

- Mínimo 15 caracteres si la contraseña es el único
  factor. Permitir al menos 64.
- Aceptar todos los caracteres imprimibles, espacios y
  Unicode.
- **No** exigir reglas de composición (mayúscula, número,
  símbolo).
- **No** forzar cambio periódico; solo ante evidencia de
  compromiso.
- **Sí** rechazar contraseñas que estén en listas de
  filtradas o comunes.
- Guardar con Argon2id (o bcrypt/scrypt) y sal por
  usuario. `[E4]`
- Ofrecer MFA; preferir factores resistentes a phishing
  (passkeys/WebAuthn). `[E4]`

**OAuth 2.0** `[E1][RFC9700]` (BCP 240, ene. 2025):

- Flujo de código de autorización con PKCE (`S256`).
  Obligatorio en clientes públicos, recomendado en todos.
- No usar el flujo implícito.
- El flujo de contraseña del propietario está prohibido.
- `redirect_uri` con coincidencia exacta de cadena.
- Refresh tokens de clientes públicos: rotación o
  ligados al emisor.
- Tokens de acceso con audiencia restringida y alcance
  mínimo.

**JWT** `[E4]`:

- Verificar firma, algoritmo esperado, `exp`, `iss`,
  `aud`. Rechazar `alg: none`.
- Vida corta. Nada sensible en el payload.
- Secreto de firma de 32 bytes o más, o clave asimétrica.
- En navegador, en cookie `HttpOnly`, no en
  `localStorage`.

## 5. Cadena de suministro

La mayor parte del código que ejecutas no lo escribiste.

### 5.1 Qué pasó en 2026

`[E3][UNIT42-NPM-2026][CHAINDROP-2026]`

- Mar.: paquete muy usado comprometido; el payload roba
  tokens de npm y GitHub para republicarse.
- Abr.: CLI de un gestor de contraseñas con script
  `preinstall` que descarga un runtime y roba
  credenciales.
- May.: 373 versiones maliciosas en 169 paquetes, sin
  robar ninguna credencial previa: envenenamiento de
  caché de Actions y extracción del token OIDC. Salieron
  con procedencia válida.
- Jun.–jul.: cuentas de empleados y ramas de release sin
  proteger; código malicioso que corre al importar, no
  solo al instalar.
- Ago.: ChainDrop, gusano que se propaga solo; entre 868
  y más de 1 300 paquetes según quién cuente.

Patrón común: script de instalación → robo de todo el
entorno (tokens, nube, Kubernetes, bases de datos) →
republicación automática.

### 5.2 Controles

1. **Lockfile + instalación reproducible**
   (`npm ci`, `pip install --require-hashes`,
   versiones fijas en Maven/Gradle).
2. **Scripts de instalación desactivados** por defecto
   (`ignore-scripts=true` en `.npmrc`).
3. **Periodo de espera** de 24–72 h para versiones
   nuevas.
4. **SCA en cada build** y alertas de CVE activadas.
5. **SBOM por release** (SPDX o CycloneDX).
6. **Menos dependencias.** Cada una es superficie de
   ataque. Antes de añadir: ¿se resuelve con la
   biblioteca estándar o con algo que ya tengo?
7. **Verificar que el paquete existe y es el correcto.**
   Los modelos inventan nombres (5.2 % comerciales,
   21.7 % abiertos) y un atacante puede registrarlos.
   `[E2][SPRACKLEN-2025]`
8. **Paquetes internos con ámbito** (`@empresa/…`)
   resueltos solo en registro interno.
9. **Imágenes base** mínimas, fijadas por digest y
   escaneadas.
10. **Procedencia firmada** (SLSA + Sigstore) como capa
    adicional, sabiendo que no prueba que el pipeline
    estuviera limpio.
11. **Publicación de paquetes** con publicación confiable
    por OIDC y 2FA resistente a phishing; sin tokens de
    larga vida.

### 5.3 SLSA

Pista **Build**: L0 sin garantías, L1 procedencia
existente, L2 plataforma de build alojada con procedencia
firmada, L3 build endurecido y aislado. La v1.2
(nov. 2025) añade la pista **Source**, que cubre la
autoría y revisión del código. `[E1][SLSA-1.2]`

Objetivo razonable: Build L2 con GitHub Actions.

### 5.4 Priorizar por explotabilidad

Una crítica en una dependencia que tu código no ejecuta
puede ser menos urgente que una media en tu endpoint de
login. Documentar con VEX los CVE que no aplican y por
qué.

## 6. Modelado de amenazas

Antes de construir cualquier flujo sensible (login,
pagos, permisos, subida de archivos, integración con
terceros, cualquier uso de LLM).

**STRIDE**, componente por componente:

| Letra | Amenaza | Pregunta |
|---|---|---|
| S | Suplantación | ¿Puede hacerse pasar por otro? |
| T | Manipulación | ¿Puede alterar datos? |
| R | Repudio | ¿Puede negar lo que hizo? |
| I | Fuga de información | ¿Qué puede ver de más? |
| D | Denegación de servicio | ¿Puede tumbarlo o encarecerlo? |
| E | Escalada | ¿Puede ganar permisos? |

**Risk storming**: sesión colaborativa que puntúa cada
riesgo por impacto × probabilidad. Se repite tras cada
funcionalidad importante. `[E4][RICHARDS-FORD-2020]`

Principios a fijar:

- **Defensa en profundidad.** Nunca un único control. Si
  todo pasa por un gateway, ese gateway es un riesgo
  concentrado: controles también detrás.
- **Mínimo privilegio** para usuarios, servicios y
  credenciales.
- **Zero trust.** No confiar por estar "dentro de la
  red". Verificar cada petición.

## 7. Pruebas de seguridad

| Tipo | Cuándo | Detecta |
|---|---|---|
| Escaneo de secretos | Pre-commit y cada commit | Credenciales filtradas |
| SAST | Cada PR | Fallos en tu código |
| SCA | Cada build | CVE en dependencias |
| Escaneo de IaC e imágenes | Cada build | Config insegura |
| DAST | Tras desplegar a staging | Fallos en ejecución |
| Fuzzing | Componentes con entrada no confiable | Caídas, A10 |
| Pentest | Antes de releases mayores | Lógica de negocio |

Herramientas habituales: gitleaks o TruffleHog (secretos),
Semgrep, CodeQL o SonarQube (SAST), Trivy, Grype u OSV
(SCA e imágenes), Syft (SBOM), OWASP ZAP (DAST).

La automatización cubre lo repetitivo; el pentest humano
cubre la lógica de negocio que ninguna herramienta ve.

## 8. Severidad y plazos

Puntuar con CVSS (0–10).

| Severidad | CVSS | Acción |
|---|---|---|
| Crítica | 9.0–10 | Bloquea release; arreglo inmediato |
| Alta | 7.0–8.9 | Antes del próximo release |
| Media | 4.0–6.9 | Siguiente sprint |
| Baja | 0.1–3.9 | Backlog con seguimiento |

Gate de release: cero críticas o altas sin justificar.

Métricas a seguir: tiempo medio de remediación, % de
críticas cerradas en plazo, tiempo de parcheo desde la
publicación del CVE, secretos detectados en commits
(objetivo: cero), cobertura de SBOM (objetivo: 100 % de
releases).

## 9. Datos personales (Colombia)

Si la app guarda datos de personas en Colombia aplica la
**Ley 1581 de 2012**. `[E1][LEY-1581]` No es asesoría
legal; es la lista mínima para el diseño.

Principios (art. 4): legalidad, finalidad, libertad,
veracidad o calidad, transparencia, acceso y circulación
restringida, seguridad, confidencialidad.

Qué implica en el código:

- **Autorización previa e informada**, guardada de forma
  que se pueda consultar después (art. 9). Registrar
  quién, cuándo y qué texto aceptó.
- **Finalidad**: recoger solo lo necesario para el fin
  declarado. Menos datos, menos riesgo.
- **Derechos del titular** (art. 8): conocer, actualizar,
  rectificar, pedir prueba de la autorización, revocar y
  pedir supresión. Diseñar desde el inicio cómo se
  exporta y se borra un usuario.
- **Datos sensibles** (art. 5): salud, biométricos,
  origen étnico, orientación política, convicciones
  religiosas, vida sexual, pertenencia sindical. Evitar
  recogerlos; si hacen falta, cifrado y acceso muy
  restringido.
- **Seguridad** (art. 4 g y 17 d): medidas técnicas,
  humanas y administrativas contra acceso, pérdida o
  adulteración.

Reglas técnicas derivadas `[E4]`:

- Cifrado en tránsito y en reposo.
- Nada de datos personales en logs, URLs ni mensajes de
  error.
- Datos reales nunca en desarrollo ni en tests.
- Copias de seguridad cifradas y con retención definida.
- Si se envían datos a un LLM de terceros: está dentro
  del tratamiento; minimizar y anonimizar.

## 10. Contenedores e infraestructura

`[E4]`

- Imagen multi-etapa; la final sin herramientas de build.
- Usuario no root. Sistema de archivos de solo lectura
  cuando se pueda.
- Sin secretos en capas ni en `ARG`/`ENV` de build.
- Base mínima y fijada por digest.
- Puertos: exponer solo el necesario.
- Base de datos nunca accesible desde Internet.
- Infraestructura como código, revisada por PR.
- Copias de seguridad automáticas y **restauración
  probada**.

## 11. Respuesta a incidentes

1. Contener: revocar credenciales, aislar.
2. Evaluar alcance con logs.
3. Erradicar y recuperar desde estado conocido.
4. Notificar a quien corresponda.
5. Post-mortem sin culpas: causa raíz, cómo se detectó,
   qué control faltó. Actualizar el modelo de amenazas.

Sin logs no hay detección ni forense (A09). Qué registrar
está en `08_backend_datos_operacion.md` §5.
