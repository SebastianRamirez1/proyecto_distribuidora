import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import Ventas from './Ventas'
import { registrarVenta, ventasPorFecha } from '../api/ventasApi'
import { listarUbicaciones } from '../api/ubicacionesApi'

vi.mock('../api/ventasApi', () => ({
  ventasPorFecha: vi.fn(),
  registrarVenta: vi.fn(),
  registrarAbono: vi.fn(),
  anularVenta: vi.fn(),
}))
vi.mock('../api/clientesApi', () => ({ listarClientes: vi.fn().mockResolvedValue([]) }))
vi.mock('../api/facturasApi', () => ({ generarFactura: vi.fn(), descargarPdfFactura: vi.fn() }))
vi.mock('../api/jornadasApi', () => ({
  obtenerEstadoJornadas: vi.fn().mockResolvedValue({
    abierta: { id: 1, fecha: '2026-12-07' },
    enCierre: null,
  }),
  liquidarJornada: vi.fn(),
  cerrarJornada: vi.fn(),
}))
vi.mock('../api/ubicacionesApi', () => ({ listarUbicaciones: vi.fn() }))
vi.mock('../api/preciosApi', () => ({
  obtenerPrecioPublico: vi.fn().mockResolvedValue({}),
  obtenerPrecioCosto: vi.fn().mockResolvedValue({}),
}))

const MINIBODEGA = {
  id: 7,
  nombre: 'Minibodega',
  activa: true,
  stockExtra: 0,
  stockAA: 12,
  stockA: 0,
  stockB: 0,
  total: 12,
}
const INACTIVA = { ...MINIBODEGA, id: 8, nombre: 'Casa vieja', activa: false, stockAA: 0 }

describe('Ventas — de dónde sale el huevo', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    ventasPorFecha.mockResolvedValue([])
    listarUbicaciones.mockResolvedValue([MINIBODEGA, INACTIVA])
    registrarVenta.mockResolvedValue({})
    window.history.replaceState(null, '', '/ventas')
  })

  it('llega con la ubicación elegida desde Inventario («Vender desde aquí»)', async () => {
    window.history.replaceState(null, '', '/ventas?desde=7')
    render(<Ventas />)
    expect(await screen.findByLabelText('Sale de')).toHaveValue('7')
  })

  it('no preselecciona una ubicación desactivada', async () => {
    window.history.replaceState(null, '', '/ventas?desde=8')
    render(<Ventas />)
    const saleDe = await screen.findByLabelText('Sale de')
    await waitFor(() => expect(saleDe).toHaveValue(''))
  })

  it('una venta desde otra ubicación envía su id; por defecto sale de la bodega principal', async () => {
    render(<Ventas />)
    const saleDe = await screen.findByLabelText('Sale de')
    expect(saleDe).toHaveValue('')
    expect(screen.queryByRole('option', { name: /Casa vieja/ })).not.toBeInTheDocument()

    await userEvent.selectOptions(screen.getByLabelText('Tipo de producto'), 'AA')
    expect(screen.getByRole('option', { name: '📦 Minibodega (12 canastas)' })).toBeEnabled()
    await userEvent.selectOptions(saleDe, '7')
    await userEvent.type(screen.getByLabelText(/Cantidad/), '3')
    await userEvent.click(screen.getByRole('button', { name: /Registrar venta/ }))

    expect(registrarVenta).toHaveBeenCalledWith(
      expect.objectContaining({ tipoProducto: 'AA', cantidad: 3, ubicacionId: 7 }),
    )
  })

  it('al elegir media canasta vuelve a la bodega principal y bloquea las demás', async () => {
    render(<Ventas />)
    const saleDe = await screen.findByLabelText('Sale de')
    await userEvent.selectOptions(saleDe, '7')

    await userEvent.selectOptions(screen.getByLabelText('Tipo de producto'), 'AA_MEDIA')
    expect(saleDe).toHaveValue('')
    expect(screen.getByRole('option', { name: /Minibodega/ })).toBeDisabled()

    await userEvent.type(screen.getByLabelText(/Cantidad/), '1')
    await userEvent.click(screen.getByRole('button', { name: /Registrar venta/ }))
    expect(registrarVenta.mock.calls[0][0]).not.toHaveProperty('ubicacionId')
  })
})
