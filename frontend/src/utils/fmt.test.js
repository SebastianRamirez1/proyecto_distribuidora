import { describe, expect, it } from 'vitest'
import { fmt, fmtMiles, parsePrecio } from './fmt'

// Intl puede usar espacio normal o de no separación según el entorno.
const normalizar = (s) => s.replace(/\s/g, ' ')

describe('fmt', () => {
  it('formatea pesos colombianos con punto de miles y sin decimales', () => {
    expect(normalizar(fmt(17000))).toBe('$ 17.000')
    expect(normalizar(fmt(1500000))).toBe('$ 1.500.000')
    expect(normalizar(fmt(0))).toBe('$ 0')
  })

  it('acepta números en texto', () => {
    expect(normalizar(fmt('16500'))).toBe('$ 16.500')
  })

  it('redondea los decimales', () => {
    expect(normalizar(fmt(16500.6))).toBe('$ 16.501')
  })

  it('usa el valor por defecto si no hay valor', () => {
    expect(fmt(null)).toBe('$ 0')
    expect(fmt(undefined, '—')).toBe('—')
  })
})

describe('parsePrecio', () => {
  it('acepta el punto como separador de miles', () => {
    expect(parsePrecio('16.500')).toBe(16500)
    expect(parsePrecio('1.500.000')).toBe(1500000)
  })

  it('acepta números sin separadores y valores numéricos', () => {
    expect(parsePrecio('16500')).toBe(16500)
    expect(parsePrecio(16500)).toBe(16500)
  })

  it('devuelve 0 para vacío o texto no numérico', () => {
    expect(parsePrecio('')).toBe(0)
    expect(parsePrecio(null)).toBe(0)
    expect(parsePrecio('abc')).toBe(0)
  })
})

describe('fmtMiles', () => {
  it('pone separador de miles sin signo de pesos', () => {
    expect(fmtMiles(16500)).toBe('16.500')
    expect(fmtMiles(null)).toBe('')
  })
})
