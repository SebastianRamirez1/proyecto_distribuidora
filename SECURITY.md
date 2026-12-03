# Política de seguridad

## Reportar una vulnerabilidad

Si encuentras un problema de seguridad, **no abras un issue público**.
Repórtalo de forma privada desde la pestaña **Security → Report a vulnerability**
de este repositorio. Responderé lo antes posible.

## Qué se protege y cómo

- **Sin secretos en el repo.** Credenciales, claves JWT y URLs de la base de datos
  solo existen como variables de entorno del servidor. El perfil `prod` no arranca
  si faltan (`APP_PASSWORD`, `JWT_SECRET`, `DB_*`…). Gitleaks revisa todo el
  historial en cada PR y GitHub bloquea pushes con secretos conocidos.
- **Sin datos reales en el repo.** Los datos de ejemplo son vacíos o ficticios y las
  copias de la base (`*.dump`, `backups/`) están ignoradas por git.
- **Autenticación** con JWT firmado con HMAC-SHA (clave aleatoria de 64+ caracteres), límite de intentos de login por IP y
  autorización en el servidor para toda la API.
- **Entrada validada** en el servidor (Bean Validation) y SQL siempre parametrizado
  (JPA). Errores en formato Problem Details sin trazas internas.
- **Cadena de suministro:** dependencias fijadas, acciones de GitHub fijadas por SHA,
  OSV-Scanner y CodeQL en cada PR, Dependabot para actualizaciones.

Las directrices completas están en [docs/directrices/05_seguridad.md](docs/directrices/05_seguridad.md).
