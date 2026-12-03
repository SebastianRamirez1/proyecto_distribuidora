import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import BancoDia from './BancoDia'
import { guardarBancoDia, obtenerBancoDia } from '../api/bancoApi'

vi.mock('../api/bancoApi', () => ({
  obtenerBancoDia: vi.fn(),
  guardarBancoDia: vi.fn(),
}))

const linea = (concepto, suma, monto) => ({ concepto, suma, monto })

const BASE = {
  fecha: '2026-11-01',
  guardado: false,
  editable: true,
  requiereSaldoInicial: false,
  desactualizado: false,
  saldoAnterior: 10000000,
  lineas: [
    linea('EFECTIVO_BODEGA', true, 2000000),
    linea('GANANCIA_BODEGA', false, 300000),
    linea('EFECTIVO_RUTA', true, 3500000),
    linea('EFECTIVO_MAYORISTAS', true, 0),
    linea('TRANSFERENCIAS_BODEGA', true, 100000),
    linea('TRANSFERENCIAS_RUTA', true, 400000),
    linea('TRANSFERENCIAS_MAYORISTAS', true, 0),
    linea('PAGOS_PROVEEDORES', false, 5000000),
  ],
  saldoFinal: 10700000,
}

describe('BancoDia', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    obtenerBancoDia.mockResolvedValue(BASE)
  })

  it('muestra el saldo anterior, los movimientos y el saldo final, y lo guarda', async () => {
    guardarBancoDia.mockResolvedValue({ ...BASE, guardado: true })
    render(<BancoDia fecha="2026-11-01" />)

    expect(await screen.findByText('$ 10.000.000')).toBeInTheDocument()
    expect(screen.getByText('Ganancia bodega')).toBeInTheDocument()
    // 10.000.000 + 2.000.000 − 300.000 + 3.500.000 + 100.000 + 400.000 − 5.000.000
    expect(screen.getByText('$ 10.700.000')).toBeInTheDocument()

    await userEvent.click(screen.getByRole('button', { name: 'Guardar banco del día' }))
    expect(guardarBancoDia).toHaveBeenCalledWith('2026-11-01', {})
    expect(await screen.findByText('Banco del día guardado')).toBeInTheDocument()
  })

  it('la primera hoja pide el saldo inicial del cuaderno', async () => {
    obtenerBancoDia.mockResolvedValue({ ...BASE, requiereSaldoInicial: true, saldoAnterior: 0 })
    guardarBancoDia.mockResolvedValue({ ...BASE, guardado: true, requiereSaldoInicial: true })
    render(<BancoDia fecha="2026-11-01" />)

    await userEvent.click(await screen.findByRole('button', { name: 'Guardar banco del día' }))
    expect(guardarBancoDia).not.toHaveBeenCalled()
    expect(screen.getByRole('alert')).toHaveTextContent('saldo inicial')

    await userEvent.type(screen.getByLabelText(/Saldo inicial/), '10.000.000')
    expect(screen.getByText('$ 10.700.000')).toBeInTheDocument()
    await userEvent.click(screen.getByRole('button', { name: 'Guardar banco del día' }))
    expect(guardarBancoDia).toHaveBeenCalledWith('2026-11-01', { saldoInicial: 10000000 })
  })

  it('avisa si lo guardado quedó desactualizado', async () => {
    obtenerBancoDia.mockResolvedValue({ ...BASE, guardado: true, desactualizado: true })
    render(<BancoDia fecha="2026-11-01" />)
    expect(await screen.findByText(/Vuelve a guardar/)).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Volver a guardar' })).toBeInTheDocument()
  })
})
