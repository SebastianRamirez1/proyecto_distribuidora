import { describe, expect, it } from 'vitest'
import { avisoPrecioManual, costosEnCero, publicoBajoCosto } from './avisosPrecio'

const publico = { precioExtra: 17000, precioAA: 16000, precioA: 15000, precioB: 13500 }
const costo = { costoExtra: 15500, costoAA: 14500, costoA: 13500, costoB: 12000 }

describe('avisosPrecio', () => {
  it('avisa del precio público bajo el costo', () => {
    expect(publicoBajoCosto({ ...publico, precioExtra: 10000 }, costo)).toEqual([
      expect.stringContaining('EXTRA'),
    ])
    expect(publicoBajoCosto(publico, costo)).toEqual([])
    // Sin costo configurado no hay contra qué comparar
    expect(publicoBajoCosto(publico, {})).toEqual([])
  })

  it('avisa de los costos en cero', () => {
    expect(costosEnCero({ ...costo, costoA: 0 })).toEqual(['A'])
    expect(costosEnCero(costo)).toEqual([])
  })

  it('avisa del precio manual bajo el costo o más del doble del público', () => {
    expect(avisoPrecioManual(100, 'A', publico, costo)).toContain('por debajo del costo')
    expect(avisoPrecioManual(999999999, 'A', publico, costo)).toContain('más del doble')
    expect(avisoPrecioManual(14800, 'A', publico, costo)).toBeNull()
    // Las medias se comparan contra la mitad
    expect(avisoPrecioManual(8000, 'EXTRA_MEDIA', publico, costo)).toBeNull()
    expect(avisoPrecioManual(7000, 'EXTRA_MEDIA', publico, costo)).toContain('costo')
  })
})
