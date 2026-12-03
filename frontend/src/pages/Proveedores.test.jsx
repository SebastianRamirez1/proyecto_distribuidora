import { render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import Proveedores from './Proveedores'
import * as api from '../api/proveedoresApi'
import { obtenerEstadoJornadas } from '../api/jornadasApi'

vi.mock('../api/proveedoresApi', () => ({
  listarProveedores: vi.fn(),
  crearProveedor: vi.fn(),
  actualizarProveedor: vi.fn(),
  cambiarEstadoProveedor: vi.fn(),
  movimientosProveedor: vi.fn(),
  registrarCargoProveedor: vi.fn(),
  registrarPagoProveedor: vi.fn(),
  anularMovimientoProveedor: vi.fn(),
}))
vi.mock('../api/jornadasApi', () => ({ obtenerEstadoJornadas: vi.fn() }))

const GRANJA = { id: 1, nombre: 'Granja Uno', notas: null, activo: true, saldo: 12000000 }
const SIN_DEUDA = { id: 2, nombre: 'Granja Dos', notas: null, activo: true, saldo: 0 }

describe('Proveedores', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    api.listarProveedores.mockResolvedValue([GRANJA, SIN_DEUDA])
    obtenerEstadoJornadas.mockResolvedValue({ abierta: { id: 1, fecha: '2026-11-01' } })
  })

  it('muestra el total adeudado y no deja pagar a quien no se le debe', async () => {
    render(<Proveedores />)
    expect(await screen.findByText('Granja Uno')).toBeInTheDocument()
    expect(screen.getAllByText('$ 12.000.000')).toHaveLength(2)
    const sinDeuda = screen.getByText('Granja Dos').closest('li')
    expect(within(sinDeuda).getByRole('button', { name: 'Pagar' })).toBeDisabled()
  })

  it('registra un pago desde el banco por defecto y otro sin tocar el banco', async () => {
    api.registrarPagoProveedor.mockResolvedValue({})
    render(<Proveedores />)
    const tarjeta = (await screen.findByText('Granja Uno')).closest('li')

    await userEvent.click(within(tarjeta).getByRole('button', { name: 'Pagar' }))
    let dialogo = screen.getByRole('dialog')
    await userEvent.type(within(dialogo).getByLabelText('Monto'), '5.000.000')
    await userEvent.click(within(dialogo).getByRole('button', { name: 'Registrar pago' }))
    expect(api.registrarPagoProveedor).toHaveBeenLastCalledWith(1, {
      monto: 5000000,
      descripcion: null,
      desdeBanco: true,
    })
    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument())

    await userEvent.click(within(tarjeta).getByRole('button', { name: 'Pagar' }))
    dialogo = screen.getByRole('dialog')
    await userEvent.type(within(dialogo).getByLabelText('Monto'), '100.000')
    await userEvent.click(within(dialogo).getByLabelText(/Se paga con el dinero del banco/))
    await userEvent.click(within(dialogo).getByRole('button', { name: 'Registrar pago' }))
    expect(api.registrarPagoProveedor).toHaveBeenLastCalledWith(1, {
      monto: 100000,
      descripcion: null,
      desdeBanco: false,
    })
  })

  it('registra una deuda nueva con su concepto', async () => {
    api.registrarCargoProveedor.mockResolvedValue({})
    render(<Proveedores />)
    const tarjeta = (await screen.findByText('Granja Uno')).closest('li')
    await userEvent.click(within(tarjeta).getByRole('button', { name: 'Deuda nueva' }))
    const dialogo = screen.getByRole('dialog')
    await userEvent.type(within(dialogo).getByLabelText('Monto'), '12.000.000')
    await userEvent.type(within(dialogo).getByLabelText(/Concepto/), 'Carro de huevo')
    await userEvent.click(within(dialogo).getByRole('button', { name: 'Registrar deuda' }))
    expect(api.registrarCargoProveedor).toHaveBeenCalledWith(1, {
      monto: 12000000,
      descripcion: 'Carro de huevo',
    })
  })

  it('muestra en el diálogo el error del servidor', async () => {
    api.registrarPagoProveedor.mockRejectedValue(new Error('El pago supera lo que se le debe'))
    render(<Proveedores />)
    const tarjeta = (await screen.findByText('Granja Uno')).closest('li')
    await userEvent.click(within(tarjeta).getByRole('button', { name: 'Pagar' }))
    const dialogo = screen.getByRole('dialog')
    await userEvent.type(within(dialogo).getByLabelText('Monto'), '99.000.000')
    await userEvent.click(within(dialogo).getByRole('button', { name: 'Registrar pago' }))
    expect(await within(dialogo).findByRole('alert')).toHaveTextContent('supera')
  })
})
