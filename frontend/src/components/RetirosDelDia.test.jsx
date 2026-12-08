import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import RetirosDelDia from './RetirosDelDia'
import { eliminarRetiro, registrarRetiro, retirosPorFecha } from '../api/retirosApi'

vi.mock('../api/retirosApi', () => ({
  retirosPorFecha: vi.fn(),
  registrarRetiro: vi.fn(),
  eliminarRetiro: vi.fn(),
}))

const FECHA = '2026-12-07'
const ARRIENDO = { id: 3, origen: 'BANCO', concepto: 'Pago arriendo', monto: 1500000 }

describe('RetirosDelDia', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    retirosPorFecha.mockResolvedValue([])
    registrarRetiro.mockResolvedValue({})
    eliminarRetiro.mockResolvedValue()
  })

  it('registra un retiro del banco con su concepto y avisa para recargar el banco', async () => {
    const onCambio = vi.fn()
    render(<RetirosDelDia fecha={FECHA} onCambio={onCambio} />)
    await screen.findByText('Sin retiros este día')

    await userEvent.selectOptions(screen.getByLabelText('Sale de'), 'BANCO')
    await userEvent.type(screen.getByLabelText('Concepto'), 'Pago arriendo')
    await userEvent.type(screen.getByLabelText('Monto'), '1.500.000')
    retirosPorFecha.mockResolvedValue([ARRIENDO])
    await userEvent.click(screen.getByRole('button', { name: 'Agregar' }))

    expect(registrarRetiro).toHaveBeenCalledWith(FECHA, {
      origen: 'BANCO',
      concepto: 'Pago arriendo',
      monto: 1500000,
    })
    const item = (await screen.findByText('Pago arriendo')).closest('li')
    expect(item).toHaveTextContent('🏦 Banco')
    expect(item).toHaveTextContent('$ 1.500.000')
    expect(onCambio).toHaveBeenCalled()
  })

  it('pide concepto y monto antes de enviar', async () => {
    render(<RetirosDelDia fecha={FECHA} />)
    await screen.findByText('Sin retiros este día')
    await userEvent.click(screen.getByRole('button', { name: 'Agregar' }))
    expect(screen.getByText('Escribe el concepto y un monto mayor a cero')).toBeInTheDocument()
    expect(registrarRetiro).not.toHaveBeenCalled()
  })

  it('elimina un retiro tras confirmar', async () => {
    retirosPorFecha.mockResolvedValue([ARRIENDO])
    vi.spyOn(window, 'confirm').mockReturnValue(true)
    render(<RetirosDelDia fecha={FECHA} />)

    await userEvent.click(
      await screen.findByRole('button', { name: 'Eliminar retiro Pago arriendo' }),
    )
    expect(eliminarRetiro).toHaveBeenCalledWith(3)
  })

  it('en un día cerrado solo se consultan: sin formulario ni botón de eliminar', async () => {
    retirosPorFecha.mockResolvedValue([ARRIENDO])
    render(<RetirosDelDia fecha={FECHA} editable={false} />)

    expect(await screen.findByText(ARRIENDO.concepto)).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Agregar' })).not.toBeInTheDocument()
    expect(screen.queryByRole('button', { name: /Eliminar retiro/ })).not.toBeInTheDocument()
  })
})
