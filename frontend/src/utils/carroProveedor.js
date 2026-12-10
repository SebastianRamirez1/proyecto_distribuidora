// Cuentas de un carro de huevo que llega de un proveedor: cuánto cuesta, en cuánto se vendería y
// la ganancia que deja. Solo calcula: no guarda nada ni mueve el inventario.
import { fmtMiles, parsePrecio } from './fmt'

export const TIPOS_CARRO = [
  { tipo: 'EXTRA', costo: 'costoExtra', precio: 'precioExtra' },
  { tipo: 'AA', costo: 'costoAA', precio: 'precioAA' },
  { tipo: 'A', costo: 'costoA', precio: 'precioA' },
  { tipo: 'B', costo: 'costoB', precio: 'precioB' },
]

/** Filas vacías con el costo y el precio público actuales, para editarlos si el carro trae otros. */
export const filasCarro = (costos, publico) =>
  TIPOS_CARRO.map(({ tipo, costo, precio }) => ({
    tipo,
    canastas: '',
    costo: fmtMiles(costos?.[costo]),
    venta: fmtMiles(publico?.[precio]),
  }))

const canastas = (v) => {
  const n = Number(String(v ?? '').replace(',', '.'))
  return Number.isFinite(n) && n > 0 ? n : 0
}

/**
 * Totales del carro. Las filas sin canastas no cuentan.
 * @returns {{ canastas: number, costo: number, venta: number, ganancia: number, porTipo: object[] }}
 */
export const calcularCarro = (filas) => {
  const porTipo = filas
    .map((f) => {
      const n = canastas(f.canastas)
      const costo = n * parsePrecio(f.costo)
      const venta = n * parsePrecio(f.venta)
      return { tipo: f.tipo, canastas: n, costo, venta, ganancia: venta - costo }
    })
    .filter((f) => f.canastas > 0)
  const suma = (k) => porTipo.reduce((a, f) => a + f[k], 0)
  return {
    canastas: suma('canastas'),
    costo: suma('costo'),
    venta: suma('venta'),
    ganancia: suma('ganancia'),
    porTipo,
  }
}
