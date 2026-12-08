// Avisos antes de guardar números que casi siempre son un error de dedo (un cero de más o de menos).
// No bloquean: el usuario confirma y la app guarda.
import { fmt } from './fmt'

const TIPOS = [
  ['EXTRA', 'precioExtra', 'costoExtra'],
  ['AA', 'precioAA', 'costoAA'],
  ['A', 'precioA', 'costoA'],
  ['B', 'precioB', 'costoB'],
]

/** Gasto desde el que se pide confirmar. */
export const GASTO_GRANDE = 1_000_000

const num = (v) => Number(v ?? 0) || 0

/** Tipos con precio público por debajo del costo (ambos configurados). */
export const publicoBajoCosto = (publico, costo) =>
  TIPOS.filter(([, p, c]) => num(publico?.[p]) > 0 && num(costo?.[c]) > num(publico?.[p])).map(
    ([tipo, p, c]) => `${tipo}: público ${fmt(num(publico[p]))} y costo ${fmt(num(costo[c]))}`,
  )

/** Tipos con costo en cero: la ganancia de esas ventas saldría igual al total vendido. */
export const costosEnCero = (costo) =>
  TIPOS.filter(([, , c]) => num(costo?.[c]) === 0).map(([tipo]) => tipo)

/** Precio unitario de referencia de un tipo de venta; las medias valen la mitad. */
const referencia = (tabla, tipoProducto, prefijo) => {
  const base = String(tipoProducto ?? '').replace('_MEDIA', '')
  const fila = TIPOS.find(([tipo]) => tipo === base)
  if (!fila) return 0
  const valor = num(tabla?.[prefijo === 'precio' ? fila[1] : fila[2]])
  return String(tipoProducto).endsWith('_MEDIA') ? valor / 2 : valor
}

/**
 * Motivo para confirmar un precio manual, o null si es razonable: por debajo del costo o más del
 * doble del precio público.
 */
export const avisoPrecioManual = (precio, tipoProducto, publico, costo) => {
  const p = num(precio)
  if (p <= 0) return null
  const c = referencia(costo, tipoProducto, 'costo')
  if (c > 0 && p < c) return `${fmt(p)} está por debajo del costo (${fmt(c)})`
  const pub = referencia(publico, tipoProducto, 'precio')
  if (pub > 0 && p > pub * 2) return `${fmt(p)} es más del doble del precio público (${fmt(pub)})`
  return null
}
