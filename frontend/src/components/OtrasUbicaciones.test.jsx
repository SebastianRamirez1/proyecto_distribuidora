import { render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import OtrasUbicaciones from './OtrasUbicaciones'
import * as api from '../api/ubicacionesApi'
import { obtenerEstadoJornadas } from '../api/jornadasApi'

vi.mock('../api/ubicacionesApi', () => ({
  listarUbicaciones: vi.fn(),
  crearUbicacion: vi.fn(),
  renombrarUbicacion: vi.fn(),
  cambiarEstadoUbicacion: vi.fn(),
  movimientosUbicacion: vi.fn(),
  registrarMovimientoUbicacion: vi.fn(),
  anularMovimientoUbicacion: vi.fn(),
}))
vi.mock('../api/jornadasApi', () => ({ obtenerEstadoJornadas: vi.fn() }))

const CASA = {
  id: 1,
  nombre: 'Casa',
  activa: true,
  stockExtra: 0,
  stockAA: 12,
  stockA: 0,
  stockB: 5,
  total: 17,
}
const VACIA = { ...CASA, id: 2, nombre: 'Minibodega', stockAA: 0, stockB: 0, total: 0 }

describe('OtrasUbicaciones', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    api.listarUbicaciones.mockResolvedValue([CASA, VACIA])
    obtenerEstadoJornadas.mockResolvedValue({ abierta: { id: 1, fecha: '2026-11-01' } })
  })

  it('muestra el stock por tipo y no deja sacar de una ubicación vacía', async () => {
    render(<OtrasUbicaciones />)
    const casa = (await screen.findByText('Casa')).closest('li')
    expect(within(casa).getByText('17 canastas')).toBeInTheDocument()
    expect(within(casa).getByText('12')).toBeInTheDocument()
    const vacia = screen.getByText('Minibodega').closest('li')
    expect(within(vacia).getByRole('button', { name: 'Sacar huevo' })).toBeDisabled()
  })

  it('deja huevo que viene de fuera sin tocar la bodega', async () => {
    api.registrarMovimientoUbicacion.mockResolvedValue({})
    const onCambioBodega = vi.fn()
    render(<OtrasUbicaciones onCambioBodega={onCambioBodega} />)
    const casa = (await screen.findByText('Casa')).closest('li')
    await userEvent.click(within(casa).getByRole('button', { name: 'Dejar huevo' }))

    const dialogo = screen.getByRole('dialog')
    await userEvent.type(within(dialogo).getByLabelText('Canastas'), '30')
    await userEvent.type(within(dialogo).getByLabelText('Nota (opcional)'), 'Sobrante ruta')
    await userEvent.click(within(dialogo).getByRole('button', { name: 'Dejar huevo' }))

    expect(api.registrarMovimientoUbicacion).toHaveBeenCalledWith(1, {
      tipo: 'ENTRADA',
      tipoProducto: 'AA',
      cantidad: 30,
      conBodega: false,
      descripcion: 'Sobrante ruta',
    })
    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument())
    expect(onCambioBodega).not.toHaveBeenCalled()
  })

  it('al pasar huevo a la bodega avisa para recargar su inventario', async () => {
    api.registrarMovimientoUbicacion.mockResolvedValue({})
    const onCambioBodega = vi.fn()
    render(<OtrasUbicaciones onCambioBodega={onCambioBodega} />)
    const casa = (await screen.findByText('Casa')).closest('li')
    await userEvent.click(within(casa).getByRole('button', { name: 'Sacar huevo' }))

    const dialogo = screen.getByRole('dialog')
    expect(within(dialogo).getByText('Hay 12 de AA en Casa')).toBeInTheDocument()
    await userEvent.type(within(dialogo).getByLabelText('Canastas'), '10')
    await userEvent.click(within(dialogo).getByLabelText(/A la bodega principal/))
    await userEvent.click(within(dialogo).getByRole('button', { name: 'Sacar huevo' }))

    expect(api.registrarMovimientoUbicacion).toHaveBeenCalledWith(
      1,
      expect.objectContaining({ tipo: 'SALIDA', cantidad: 10, conBodega: true }),
    )
    await waitFor(() => expect(onCambioBodega).toHaveBeenCalled())
  })

  it('muestra en el diálogo el error del servidor', async () => {
    api.registrarMovimientoUbicacion.mockRejectedValue(new Error('Stock insuficiente para AA'))
    render(<OtrasUbicaciones />)
    const casa = (await screen.findByText('Casa')).closest('li')
    await userEvent.click(within(casa).getByRole('button', { name: 'Dejar huevo' }))
    const dialogo = screen.getByRole('dialog')
    await userEvent.type(within(dialogo).getByLabelText('Canastas'), '5')
    await userEvent.click(within(dialogo).getByLabelText(/De la bodega principal/))
    await userEvent.click(within(dialogo).getByRole('button', { name: 'Dejar huevo' }))
    expect(await within(dialogo).findByRole('alert')).toHaveTextContent('Stock insuficiente')
  })
})
