import { render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import Proveedores from './Proveedores'
import * as api from '../api/proveedoresApi'
import { obtenerEstadoJornadas } from '../api/jornadasApi'
import { obtenerBancoDia } from '../api/bancoApi'
import { obtenerPrecioCosto, obtenerPrecioPublico } from '../api/preciosApi'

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
vi.mock('../api/bancoApi', () => ({ obtenerBancoDia: vi.fn() }))
vi.mock('../api/preciosApi', () => ({
  obtenerPrecioCosto: vi.fn(),
  obtenerPrecioPublico: vi.fn(),
}))

const GRANJA = { id: 1, nombre: 'Granja Uno', notas: null, activo: true, saldo: 12000000 }
const SIN_DEUDA = { id: 2, nombre: 'Granja Dos', notas: null, activo: true, saldo: 0 }

describe('Proveedores', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    api.listarProveedores.mockResolvedValue([GRANJA, SIN_DEUDA])
    obtenerEstadoJornadas.mockResolvedValue({ abierta: { id: 1, fecha: '2026-11-01' } })
    obtenerBancoDia.mockResolvedValue({
      guardado: true,
      requiereSaldoInicial: false,
      saldoFinal: 150000000,
      disponible: 200000000,
    })
    obtenerPrecioCosto.mockResolvedValue({
      costoExtra: 15000,
      costoAA: 14000,
      costoA: 13500,
      costoB: 12000,
    })
    obtenerPrecioPublico.mockResolvedValue({
      precioExtra: 17000,
      precioAA: 16000,
      precioA: 15000,
      precioB: 13000,
    })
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

  it('muestra lo disponible en el banco hoy y pide confirmar si el pago lo supera', async () => {
    obtenerBancoDia.mockResolvedValue({
      guardado: true,
      requiereSaldoInicial: false,
      saldoFinal: 9000000,
      disponible: 3000000,
    })
    api.registrarPagoProveedor.mockResolvedValue({})
    const confirmar = vi.spyOn(window, 'confirm').mockReturnValue(false)
    render(<Proveedores />)
    const tarjeta = (await screen.findByText('Granja Uno')).closest('li')
    await waitFor(() => expect(obtenerEstadoJornadas).toHaveBeenCalled())
    await userEvent.click(within(tarjeta).getByRole('button', { name: 'Pagar' }))
    const dialogo = screen.getByRole('dialog')
    expect(await within(dialogo).findByText('$ 3.000.000')).toBeInTheDocument()
    expect(obtenerBancoDia).toHaveBeenCalledWith('2026-11-01')

    await userEvent.type(within(dialogo).getByLabelText('Monto'), '5.000.000')
    expect(within(dialogo).getByText(/mayor que lo que hay en el banco/)).toBeInTheDocument()
    await userEvent.click(within(dialogo).getByRole('button', { name: 'Registrar pago' }))
    expect(confirmar).toHaveBeenCalled()
    expect(api.registrarPagoProveedor).not.toHaveBeenCalled()

    // Si no sale del banco, no se compara con el banco
    await userEvent.click(within(dialogo).getByLabelText(/Se paga con el dinero del banco/))
    expect(within(dialogo).queryByText('$ 3.000.000')).not.toBeInTheDocument()
    await userEvent.click(within(dialogo).getByRole('button', { name: 'Registrar pago' }))
    expect(confirmar).toHaveBeenCalledTimes(1)
    expect(api.registrarPagoProveedor).toHaveBeenCalledWith(1, {
      monto: 5000000,
      descripcion: null,
      desdeBanco: false,
    })
    confirmar.mockRestore()
  })

  it('calcula el costo y la ganancia del carro y lo usa como monto de la deuda', async () => {
    api.registrarCargoProveedor.mockResolvedValue({})
    render(<Proveedores />)
    const tarjeta = (await screen.findByText('Granja Uno')).closest('li')
    await userEvent.click(within(tarjeta).getByRole('button', { name: 'Deuda nueva' }))
    const dialogo = screen.getByRole('dialog')
    await waitFor(() =>
      expect(within(dialogo).getByLabelText('Costo por canasta EXTRA')).toHaveValue('15.000'),
    )
    await userEvent.type(within(dialogo).getByLabelText('Canastas EXTRA'), '100')
    await userEvent.type(within(dialogo).getByLabelText('Canastas A'), '50')
    // 100 × 15.000 + 50 × 13.500 = 2.175.000; venta 1.700.000 + 750.000 = 2.450.000
    expect(within(dialogo).getByText('$ 2.175.000')).toBeInTheDocument()
    expect(within(dialogo).getByText('$ 275.000 (11 %)')).toBeInTheDocument()

    await userEvent.click(
      within(dialogo).getByRole('button', { name: 'Usar $ 2.175.000 como monto de la deuda' }),
    )
    expect(within(dialogo).getByLabelText('Monto')).toHaveValue('2.175.000')
    await userEvent.click(within(dialogo).getByRole('button', { name: 'Registrar deuda' }))
    expect(api.registrarCargoProveedor).toHaveBeenCalledWith(1, {
      monto: 2175000,
      descripcion: null,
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
