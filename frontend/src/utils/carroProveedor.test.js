import { describe, expect, it } from 'vitest'
import { calcularCarro, filasCarro } from './carroProveedor'

const COSTOS = { costoExtra: 15000, costoAA: 14000, costoA: 13500, costoB: 12000 }
const PUBLICO = { precioExtra: 17000, precioAA: 16000, precioA: 15000, precioB: 13000 }

describe('carroProveedor', () => {
  it('arma una fila por tipo con el costo y el precio público actuales', () => {
    expect(filasCarro(COSTOS, PUBLICO)).toEqual([
      { tipo: 'EXTRA', canastas: '', costo: '15.000', venta: '17.000' },
      { tipo: 'AA', canastas: '', costo: '14.000', venta: '16.000' },
      { tipo: 'A', canastas: '', costo: '13.500', venta: '15.000' },
      { tipo: 'B', canastas: '', costo: '12.000', venta: '13.000' },
    ])
    expect(filasCarro(null, null)[0]).toEqual({ tipo: 'EXTRA', canastas: '', costo: '', venta: '' })
  })

  it('suma costo, venta y ganancia solo de los tipos con canastas', () => {
    const filas = filasCarro(COSTOS, PUBLICO)
    filas[0].canastas = '100' // EXTRA: 1.500.000 → 1.700.000
    filas[2].canastas = '50,5' // A: 681.750 → 757.500
    const r = calcularCarro(filas)
    expect(r.canastas).toBe(150.5)
    expect(r.costo).toBe(2181750)
    expect(r.venta).toBe(2457500)
    expect(r.ganancia).toBe(275750)
    expect(r.porTipo.map((f) => f.tipo)).toEqual(['EXTRA', 'A'])
  })

  it('usa el precio escrito para este carro y deja ver la pérdida', () => {
    const filas = filasCarro(COSTOS, PUBLICO)
    filas[1] = { ...filas[1], canastas: '10', costo: '16.500' }
    expect(calcularCarro(filas).ganancia).toBe(-5000)
  })

  it('ignora canastas vacías, negativas o que no son número', () => {
    const filas = filasCarro(COSTOS, PUBLICO).map((f, i) => ({
      ...f,
      canastas: ['', '-5', 'abc', '0'][i],
    }))
    expect(calcularCarro(filas)).toEqual({
      canastas: 0,
      costo: 0,
      venta: 0,
      ganancia: 0,
      porTipo: [],
    })
  })
})
