# 0001. Monolito con arquitectura hexagonal (Clean Architecture)

Fecha: 2026-12-02 (registra una decisión tomada al inicio del proyecto)
Estado: aceptada

## Contexto
Un solo negocio (distribuidora de huevos) con 1–2 usuarias concurrentes.
Atributos de calidad críticos: corrección de los datos de caja e inventario,
mantenibilidad (lo mantiene una sola persona) y bajo costo de operación.
Las reglas de negocio (precios especiales, descuentos por volumen, media
canasta, jornadas, fiados) cambian más que la tecnología.

## Opciones
1. Monolito en capas tradicional (controller → service → repository JPA).
   Pro: lo más rápido de escribir. Contra: el dominio queda atado a JPA y
   a Spring, y es difícil de testear sin base de datos.
2. Monolito hexagonal: dominio puro + casos de uso + adaptadores.
   Pro: dominio testeable con tests unitarios simples; se puede cambiar
   persistencia o transporte sin tocar reglas. Contra: más archivos
   (entidad de dominio + entidad JPA + mapper).
3. Microservicios. Contra: complejidad operativa sin ningún atributo de
   calidad que la justifique para este tamaño.

## Decisión
Opción 2. Un único desplegable (Spring Boot sirve también el frontend
React compilado) con tres capas: `domain`, `application`, `infrastructure`.
Las dependencias apuntan hacia `domain`; `domain` no importa Spring ni JPA.

## Consecuencias
- Se gana: reglas de negocio aisladas y testeables; un solo despliegue en Railway.
- Se pierde: duplicación entidad de dominio / entidad JPA y sus mappers.
- Vigilar: que no entren imports de `org.springframework` o
  `jakarta.persistence` en `domain/` (hoy hay 0).
