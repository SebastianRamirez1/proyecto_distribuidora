---
titulo: Git, Pull Requests y CI/CD
dominio: control de versiones y entrega
cuando_usar: al crear ramas, abrir PR o tocar el pipeline
version: 2.0
fecha: 2026-11-10
---

# 03 · Git y CI/CD

## 1. Modelo de ramas

### 1.1 Por defecto: ramas cortas sobre `main`

```
main            siempre desplegable, protegido
 ├─ feat/…      vive horas o 1–2 días
 ├─ fix/…
 └─ chore/…
```

Por qué: la investigación de DORA asocia mejor
rendimiento con tener 3 o menos ramas activas, integrar
al tronco al menos una vez al día y no tener congelación
de código ni fases de estabilización. `[E3][DORA-TBD]`
Y los lotes pequeños son una de las siete capacidades que
hacen que la IA mejore la entrega. `[E3][DORA-2025]`

Reglas:

- Nunca commit directo a `main`.
- Rama nueva siempre desde `main` actualizado.
- Si una rama pasa de 2–3 días, partir el trabajo.
- Funcionalidad a medias se integra apagada tras un
  *feature flag*, no se guarda en una rama larga.

### 1.2 Variante con `develop`

Usarla solo si hay un entorno de staging donde varias
funcionalidades se validan juntas antes de publicar.

```
main      producción
 └─ develop   integración / staging
      ├─ feature/…
      └─ fix/…
hotfix/…  sale de main y vuelve a main y develop
```

Orden de cierre: `feature/* → develop` de una en una
esperando CI; luego `develop → main` con todo verde.
No acumular PR abiertos: cuanto más espera una rama, más
diverge.

## 2. Protección de `main`

`Settings → Rules → Rulesets → New ruleset`

| Opción | Valor |
|---|---|
| Restrict deletions | Sí |
| Require a pull request | Sí |
| Required approvals | 1 en equipo |
| Block force pushes | Sí |
| Require status checks | Sí |
| Checks requeridos | `lint-and-typecheck`, `test` |
| Require signed commits | Recomendado |

Proteger también las ramas de release. Varios ataques de
2026 entraron por ramas sin protección a las que se pudo
hacer push directo. `[E3][UNIT42-NPM-2026]`

## 3. Flujo diario

```bash
git checkout main && git pull origin main
git checkout -b feat/nombre-descriptivo

git add src/modules/mi-modulo/
git commit -m "feat(mi-modulo): descripción"
git push -u origin feat/nombre-descriptivo

gh pr create --base main \
  --title "feat(mi-modulo): descripción" \
  --body "## Qué hace
- …
## Cómo probar
- …"

gh pr merge <n> --squash --delete-branch
```

Poner la rama al día:

```bash
git fetch origin
git rebase origin/main
git push --force-with-lease
```

`--force-with-lease` falla si alguien más empujó; `--force`
pisa sin mirar. Usar siempre el primero.

## 4. Commits convencionales

`<tipo>(<ámbito>): <descripción en imperativo>`

| Tipo | Uso |
|---|---|
| `feat` | Funcionalidad nueva |
| `fix` | Corrección |
| `refactor` | Sin cambio de comportamiento |
| `test` | Tests |
| `docs` | Documentación |
| `chore` | Mantenimiento, dependencias |
| `ci` | Pipeline |
| `perf` | Rendimiento |

Reglas:

- Un commit, una intención.
- El cuerpo explica el porqué cuando no es obvio.
- Cambio incompatible: `feat!:` o pie `BREAKING CHANGE:`.
- Código generado por IA: el autor humano que lo integra
  responde por él; mantener la línea `Co-Authored-By`.

## 5. Pull Requests

Tamaño: que se pueda revisar en una sentada. Guía de
oficio: menos de ~400 líneas cambiadas. `[E4]` Con IA es
fácil generar PR enormes; partirlos por tarea de la spec.

Plantilla del cuerpo:

```markdown
## Qué hace
## Por qué
## Cómo probar
## Evidencia
Salida de tests / captura.
## Riesgos y reversión
## Hecho con IA
Qué partes, y qué revisé a mano.
```

Qué mira el revisor, en este orden:

1. ¿Hace lo que dice la spec? ¿Hay tests que lo prueben?
2. Autorización, validación de entrada, secretos.
3. Dependencias nuevas: ¿existen, están fijadas?
4. Manejo de errores y casos borde.
5. Límites de arquitectura respetados.
6. Duplicación con código existente.
7. Estilo, al final y solo si el linter no lo cubre.

Trampas que DORA señala: exigir muchas aprobaciones
empuja a agrupar cambios en PR grandes; la revisión
asíncrona lenta retrasa la integración. `[E3][DORA-TBD]`
Revisar pronto y en pequeño.

## 6. Anatomía del pipeline

```
push / PR
 → lint + typecheck
 → build
 → tests unitarios y de integración (cobertura)
 → SAST + escaneo de secretos
 → SCA de dependencias + SBOM
 → build de imagen + escaneo
 → deploy a staging
 → DAST + pruebas E2E de humo
 → gate de release
 → deploy a producción (progresivo)
 → verificación post-deploy
```

Cada etapa puede detener el pipeline. Política de gate:
bloquear si hay artefacto sin firmar o vulnerabilidad
alta/crítica sin justificar (ver `05_seguridad.md` §8).

Tiempos: el feedback del PR debe llegar en minutos. Si
pasa de ~10 min, paralelizar o mover lo lento a una etapa
posterior. `[E4]` Referencia de un piloto real con GitLab,
Nexus, SonarQube, ZAP y Kubernetes: pipeline completa en
unos 15 minutos. `[E3][ZAVALA-2025]`

## 7. GitHub Actions — base endurecida

```yaml
name: CI
on:
  push:
    branches: [main]
  pull_request:
    branches: [main]

permissions:
  contents: read

concurrency:
  group: ci-${{ github.ref }}
  cancel-in-progress: true

jobs:
  lint-and-typecheck:
    runs-on: ubuntu-latest
    timeout-minutes: 10
    steps:
      # Fijar por SHA completo, no por etiqueta
      - uses: actions/checkout@<SHA> # v4
        with:
          persist-credentials: false
      - uses: actions/setup-node@<SHA> # v4
        with:
          node-version: '20'
          cache: 'npm'
      - run: npm ci --ignore-scripts
      - run: npm run typecheck
      - run: npm run lint

  test:
    runs-on: ubuntu-latest
    needs: lint-and-typecheck
    timeout-minutes: 15
    services:
      postgres:
        image: postgres:16-alpine
        env:
          POSTGRES_DB: app_test
          POSTGRES_USER: postgres
          POSTGRES_PASSWORD: postgres
        ports: ['5432:5432']
        options: >-
          --health-cmd pg_isready
          --health-interval 10s
          --health-timeout 5s
          --health-retries 5
    env:
      NODE_ENV: test
      DATABASE_URL: >-
        postgresql://postgres:postgres@localhost:5432/app_test
    steps:
      - uses: actions/checkout@<SHA> # v4
        with:
          persist-credentials: false
      - uses: actions/setup-node@<SHA> # v4
        with:
          node-version: '20'
          cache: 'npm'
      - run: npm ci --ignore-scripts
      - run: npx prisma generate
      - run: npx prisma db push
      - run: npm test -- --coverage
```

`<SHA>` es el hash de 40 caracteres del commit de la
versión que quieres. Se obtiene en la página de releases
de cada acción; dejar la versión en un comentario al
lado.

## 8. Endurecer el pipeline (NO NEGOCIABLE)

Contexto: en 2026 una serie de gusanos de npm robó tokens
desde ejecutores de CI y se republicó solo. En mayo, 373
versiones maliciosas en 169 paquetes salieron con
procedencia SLSA válida tras envenenar la caché de
Actions y extraer el token OIDC de la memoria del
ejecutor. En agosto, ChainDrop afectó a entre 868 y más
de 1 300 paquetes, según la fuente, entrando por la
cuenta de GitHub de un mantenedor. `[E3][UNIT42-NPM-2026][CHAINDROP-2026]`

Controles:

- **Acciones fijadas por SHA.** Las etiquetas se pueden
  mover. Es además el fallo más frecuente en PR hechos
  por agentes. `[E3][SAKIB-2026]`
- **`permissions:` mínimas** a nivel de workflow y subir
  solo en el job que lo necesite.
- **Sin secretos de larga vida.** Federación OIDC con la
  nube; si no hay alternativa, secretos por entorno.
- **`pull_request_target` prohibido** si se hace checkout
  del código del PR. Los PR de forks no reciben secretos.
- **No interpolar** `${{ github.event.* }}` dentro de
  `run:`; pasarlo por `env:` y entrecomillar.
- **`npm ci --ignore-scripts`** en CI. Si un paquete
  necesita su script, permitirlo de forma explícita.
- **Lockfile obligatorio** y `npm ci`, nunca `install`.
- **Periodo de espera** de 24–72 h antes de adoptar una
  versión recién publicada (opción de edad mínima del
  gestor o de Renovate; confirmar el nombre exacto en la
  documentación de tu versión).
- **Salida de red restringida** en CI cuando se pueda.
- **Entornos con aprobación** para producción.
- **Ejecutores efímeros.** Nunca auto-hospedados en repos
  públicos.
- **Imágenes base por digest** (`@sha256:…`).

Si se instaló una versión comprometida: tratar la máquina
y el ejecutor como comprometidos, reconstruir, rotar
TODOS los secretos accesibles y revisar commits y
workflows inesperados. `[E3][CHAINDROP-2026]`

Aviso: procedencia válida no prueba que el pipeline
estuviera limpio. Es una capa, no la defensa.
`[E3][UNIT42-NPM-2026]`

## 9. Despliegue

- Mismo artefacto en todos los entornos; solo cambia la
  configuración.
- Migraciones compatibles hacia atrás: expandir, migrar,
  contraer (ver `08_backend_datos_operacion.md` §3).
- Despliegue progresivo cuando haya tráfico real: canary
  o azul/verde, con criterio automático de reversión.
- La reversión se ensaya; un plan nunca probado no cuenta.
- Staging apagado cuando no se usa: suele ser el mayor
  gasto de entornos no productivos. `[E4]`

| Infraestructura | Encaja cuando |
|---|---|
| PaaS (Railway, similares) | Proyecto pequeño, poco tiempo de operación |
| Nube con contenedores | Necesitas control y elasticidad |
| On-premise | Requisito legal o de latencia |
| Híbrida | Datos sensibles dentro, cómputo fuera |

## 10. Métricas de entrega

Las cinco de DORA `[E3]` (referencia ○ en `FUENTES.md`
§5):

| Métrica | Mide |
|---|---|
| Frecuencia de despliegue | Rendimiento |
| Tiempo de entrega del cambio | Rendimiento |
| Tasa de fallo de cambios | Estabilidad |
| Tiempo de recuperación | Estabilidad |
| Tasa de retrabajo | Estabilidad |

Mirarlas juntas. Subir velocidad a costa de estabilidad
es justo el patrón que se observa al adoptar IA sin
bases. `[E3][DORA-2025]`

## 11. Comandos de referencia

```bash
gh pr list
gh run list --branch <rama> --limit 3
gh run view <id> --log-failed

git log --oneline origin/main..HEAD
git reset HEAD~1        # deshace commit, conserva cambios
git restore --staged <archivo>
git stash -u            # guarda también sin seguimiento
```
