import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import GastosDelDia from './GastosDelDia'
import { eliminarGasto, gastosPorFecha, registrarGasto } from '../api/gastosApi'

vi.mock('../api/gastosApi', () => ({
  gastosPorFecha: vi.fn(),
  registrarGasto: vi.fn(),
  eliminarGasto: vi.fn(),
}))

const BOLSAS = { id: 1, concepto: 'Bolsas', monto: 15000 }

describe('GastosDelDia', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('lista los gastos y muestra el total', async () => {
    gastosPorFecha.mockResolvedValue([BOLSAS, { id: 2, concepto: 'Comida', monto: 8000 }])
    render(<GastosDelDia fecha="2026-11-01" jornadaId={1} />)
    expect(await screen.findByText('Bolsas')).toBeInTheDocument()
    expect(screen.getByText('$ 23.000')).toBeInTheDocument()
  })

  it('registra un gasto con el monto en formato colombiano y avisa del cambio', async () => {
    gastosPorFecha.mockResolvedValueOnce([]).mockResolvedValueOnce([BOLSAS])
    registrarGasto.mockResolvedValue(BOLSAS)
    const onCambio = vi.fn()
    render(<GastosDelDia fecha="2026-11-01" jornadaId={7} onCambio={onCambio} />)

    await userEvent.type(screen.getByLabelText('Concepto'), 'Bolsas')
    await userEvent.type(screen.getByLabelText('Monto'), '15.000')
    await userEvent.click(screen.getByRole('button', { name: 'Agregar' }))

    expect(registrarGasto).toHaveBeenCalledWith({ concepto: 'Bolsas', monto: 15000, jornadaId: 7 })
    expect(await screen.findByText('Bolsas')).toBeInTheDocument()
    expect(onCambio).toHaveBeenCalled()
  })

  it('no envía un gasto sin monto', async () => {
    gastosPorFecha.mockResolvedValue([])
    render(<GastosDelDia fecha="2026-11-01" jornadaId={1} />)
    await userEvent.type(screen.getByLabelText('Concepto'), 'Bolsas')
    await userEvent.click(screen.getByRole('button', { name: 'Agregar' }))
    expect(registrarGasto).not.toHaveBeenCalled()
    expect(screen.getByRole('alert')).toHaveTextContent('monto mayor a cero')
  })

  it('pide confirmar un gasto de un millón o más y no lo envía si se cancela', async () => {
    gastosPorFecha.mockResolvedValue([])
    const confirmar = vi.spyOn(window, 'confirm').mockReturnValue(false)
    render(<GastosDelDia fecha="2026-11-01" jornadaId={1} />)

    await userEvent.type(screen.getByLabelText('Concepto'), 'Gasolina')
    await userEvent.type(screen.getByLabelText('Monto'), '900.000.000')
    await userEvent.click(screen.getByRole('button', { name: 'Agregar' }))

    expect(confirmar).toHaveBeenCalledWith(expect.stringContaining('$ 900.000.000'))
    expect(registrarGasto).not.toHaveBeenCalled()
    confirmar.mockRestore()
  })

  it('elimina un gasto tras confirmar', async () => {
    gastosPorFecha.mockResolvedValueOnce([BOLSAS]).mockResolvedValueOnce([])
    eliminarGasto.mockResolvedValue()
    vi.spyOn(window, 'confirm').mockReturnValue(true)
    render(<GastosDelDia fecha="2026-11-01" jornadaId={1} />)

    await userEvent.click(await screen.findByRole('button', { name: 'Eliminar gasto Bolsas' }))

    expect(eliminarGasto).toHaveBeenCalledWith(1)
    await waitFor(() => expect(screen.getByText('Sin gastos este día')).toBeInTheDocument())
  })

  it('en una jornada cerrada solo muestra, sin formulario ni eliminar', async () => {
    gastosPorFecha.mockResolvedValue([BOLSAS])
    render(<GastosDelDia fecha="2026-10-01" jornadaId={null} />)
    expect(await screen.findByText('Bolsas')).toBeInTheDocument()
    expect(screen.queryByLabelText('Concepto')).not.toBeInTheDocument()
    expect(screen.queryByRole('button', { name: /Eliminar/ })).not.toBeInTheDocument()
  })
})
