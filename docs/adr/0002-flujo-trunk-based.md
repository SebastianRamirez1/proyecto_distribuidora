# 0002. Flujo trunk-based: ramas cortas sobre main

Fecha: 2026-12-02
Estado: aceptada (reemplaza el flujo main + develop)

## Contexto
El repo usaba GitFlow simplificado (`feature → develop → main`). En la
práctica `develop` y `main` vivían en el mismo commit y cada cambio pasaba
dos veces por PR sin aportar control adicional. Un solo desarrollador,
merge a `main` despliega a producción en Railway.

## Opciones
1. Mantener `develop` como rama de integración. Contra: doble PR, ramas
   que se desincronizan, sin entorno de staging que la justifique.
2. Trunk-based: ramas cortas desde `main`, PR con CI en verde, merge a `main`.
   Pro: menos fricción, lotes pequeños (DORA). Contra: `main` debe estar
   protegida y el CI ser confiable, porque cada merge va a producción.

## Decisión
Opción 2, según `docs/directrices/03_git_y_cicd.md`. `develop` se eliminó
el 2026-12-02 (era idéntica a `main`, sin trabajo perdido).

## Consecuencias
- Se gana: un solo PR por cambio, historia lineal y sencilla.
- Se pierde: el "colchón" de `develop` antes de producción.
- Vigilar: activar el ruleset de `main` (hoy está desactivado) con CI
  obligatorio; ese es el control que reemplaza a `develop`.
