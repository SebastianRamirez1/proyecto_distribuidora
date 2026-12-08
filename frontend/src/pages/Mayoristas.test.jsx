import { render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import Mayoristas from './Mayoristas'
import * as api from '../api/mayoristasApi'
import { obtenerEstadoJornadas } from '../api/jornadasApi'
import { listarUbicaciones } from '../api/ubicacionesApi'

vi.mock('../api/mayoristasApi', () => ({
  listarMayoristas: vi.fn(),
  crearMayorista: vi.fn(),
  actualizarMayorista: vi.fn(),
  cambiarEstadoMayorista: vi.fn(),
  movimientosMayorista: vi.fn(),
  registrarVentaMayorista: vi.fn(),
  registrarAbonoMayorista: vi.fn(),
  anularMovimientoMayorista: vi.fn(),
}))
vi.mock('../api/jornadasApi', () => ({ obtenerEstadoJornadas: vi.fn() }))
vi.mock('../api/ubicacionesApi', () => ({ listarUbicaciones: vi.fn() }))

const UNO = { id: 1, nombre: 'Mayorista Uno', notas: null, activo: true, saldo: 1580000 }
const DOS = { id: 2, nombre: 'Mayorista Dos', notas: null, activo: true, saldo: -50000 }
const VIEJO = { id: 3, nombre: 'Mayorista Viejo', notas: null, activo: false, saldo: 0 }

describe('Mayoristas', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    api.listarMayoristas.mockResolvedValue([UNO, DOS, VIEJO])
    obtenerEstadoJornadas.mockResolvedValue({ abierta: { id: 1, fecha: '2026-11-01' } })
    listarUbicaciones.mockResolvedValue([])
    window.history.replaceState(null, '', '/mayoristas')
  })

  it('muestra los activos, el saldo a favor y el total', async () => {
    render(<Mayoristas />)
    expect(await screen.findByText('Mayorista Uno')).toBeInTheDocument()
    expect(screen.getByText('$ 50.000 a favor')).toBeInTheDocument()
    expect(screen.getByText('$ 1.530.000')).toBeInTheDocument()
    expect(screen.queryByText('Mayorista Viejo')).not.toBeInTheDocument()

    await userEvent.click(screen.getByLabelText('Ver desactivados'))
    expect(screen.getByText('Mayorista Viejo')).toBeInTheDocument()
  })

  it('registra una venta especial con el total calculado', async () => {
    api.registrarVentaMayorista.mockResolvedValue({})
    render(<Mayoristas />)
    const tarjeta = (await screen.findByText('Mayorista Uno')).closest('li')
    await userEvent.click(within(tarjeta).getByRole('button', { name: 'Venta' }))

    const dialogo = screen.getByRole('dialog')
    await userEvent.type(within(dialogo).getByLabelText('Canastas'), '100')
    await userEvent.type(within(dialogo).getByLabelText('Precio acordado por canasta'), '15.800')
    expect(within(dialogo).getByText('$ 1.580.000')).toBeInTheDocument()
    await userEvent.click(within(dialogo).getByRole('button', { name: 'Registrar venta' }))

    expect(api.registrarVentaMayorista).toHaveBeenCalledWith(1, {
      tipoProducto: 'AA',
      cantidad: 100,
      precioUnitario: 15800,
    })
    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument())
  })

  it('una venta grande puede salir de otra bodega', async () => {
    const HUGO = {
      id: 5,
      nombre: 'Bodega Hugo',
      activa: true,
      stockExtra: 0,
      stockAA: 600,
      stockA: 0,
      stockB: 0,
      total: 600,
    }
    listarUbicaciones.mockResolvedValue([HUGO])
    api.registrarVentaMayorista.mockResolvedValue({})
    // Llega desde Inventario → «Vender desde aquí»
    window.history.replaceState(null, '', '/mayoristas?desde=5')
    render(<Mayoristas />)
    expect(await screen.findByText(/Venta desde Bodega Hugo/)).toBeInTheDocument()
    const tarjeta = screen.getByText('Mayorista Uno').closest('li')
    await userEvent.click(within(tarjeta).getByRole('button', { name: 'Venta' }))

    const dialogo = screen.getByRole('dialog')
    expect(within(dialogo).getByLabelText('Sale de')).toHaveValue('5')
    expect(within(dialogo).getByText('Hay 600 de AA en Bodega Hugo')).toBeInTheDocument()
    await userEvent.type(within(dialogo).getByLabelText('Canastas'), '550')
    await userEvent.type(within(dialogo).getByLabelText('Precio acordado por canasta'), '15.800')
    await userEvent.click(within(dialogo).getByRole('button', { name: 'Registrar venta' }))

    expect(api.registrarVentaMayorista).toHaveBeenCalledWith(1, {
      tipoProducto: 'AA',
      cantidad: 550,
      precioUnitario: 15800,
      ubicacionId: 5,
    })
  })

  it('solo deja anular movimientos de la jornada abierta', async () => {
    api.movimientosMayorista.mockResolvedValue([
      { id: 10, tipo: 'ABONO', fecha: '2026-11-01', monto: 200000, medioPago: 'TRANSFERENCIA' },
      {
        id: 11,
        tipo: 'SALDO_INICIAL',
        fecha: '2026-10-01',
        monto: 500000,
        descripcion: 'Cuaderno',
      },
    ])
    render(<Mayoristas />)
    const tarjeta = (await screen.findByText('Mayorista Uno')).closest('li')
    await userEvent.click(within(tarjeta).getByRole('button', { name: 'Movimientos' }))

    const dialogo = screen.getByRole('dialog')
    expect(await within(dialogo).findByText('Cuaderno')).toBeInTheDocument()
    expect(within(dialogo).getAllByRole('button', { name: /^Anular/ })).toHaveLength(1)
  })

  it('muestra el error del servidor al desactivar con saldo', async () => {
    api.cambiarEstadoMayorista.mockRejectedValue(new Error('No se puede desactivar'))
    render(<Mayoristas />)
    const tarjeta = (await screen.findByText('Mayorista Uno')).closest('li')
    await userEvent.click(within(tarjeta).getByRole('button', { name: 'Desactivar' }))
    expect(await screen.findByRole('alert')).toHaveTextContent('No se puede desactivar')
  })

  it('muestra dentro del diálogo el error de stock y lo deja abierto', async () => {
    api.registrarVentaMayorista.mockRejectedValue(new Error('Stock insuficiente para AA'))
    render(<Mayoristas />)
    const tarjeta = (await screen.findByText('Mayorista Uno')).closest('li')
    await userEvent.click(within(tarjeta).getByRole('button', { name: 'Venta' }))
    const dialogo = screen.getByRole('dialog')
    await userEvent.type(within(dialogo).getByLabelText('Canastas'), '5')
    await userEvent.type(within(dialogo).getByLabelText('Precio acordado por canasta'), '100')
    await userEvent.click(within(dialogo).getByRole('button', { name: 'Registrar venta' }))
    expect(await within(dialogo).findByRole('alert')).toHaveTextContent('Stock insuficiente')
  })
})
