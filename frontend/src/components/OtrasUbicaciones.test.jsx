import { render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import OtrasUbicaciones from './OtrasUbicaciones'
import * as api from '../api/ubicacionesApi'
import { obtenerEstadoJornadas } from '../api/jornadasApi'
import { registrarEnCarroRuta } from '../api/rutaApi'
import { MemoryRouter, Route, Routes, useLocation } from 'react-router-dom'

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
vi.mock('../api/rutaApi', () => ({ registrarEnCarroRuta: vi.fn() }))

function Destino() {
  const { pathname, search } = useLocation()
  return <p>{`En ${pathname}${search}`}</p>
}

/** El componente navega a Ventas o Mayoristas: se monta dentro de un router. */
const montar = (ui) =>
  render(
    <MemoryRouter initialEntries={['/inventario']}>
      <Routes>
        <Route path="/inventario" element={ui} />
        <Route path="*" element={<Destino />} />
      </Routes>
    </MemoryRouter>,
  )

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
    montar(<OtrasUbicaciones />)
    const casa = (await screen.findByText('Casa')).closest('li')
    expect(within(casa).getByText('17 canastas')).toBeInTheDocument()
    expect(within(casa).getByText('12')).toBeInTheDocument()
    const vacia = screen.getByText('Minibodega').closest('li')
    expect(within(vacia).getByRole('button', { name: 'Sacar huevo' })).toBeDisabled()
  })

  it('deja huevo que viene de fuera sin tocar la bodega', async () => {
    api.registrarMovimientoUbicacion.mockResolvedValue({})
    const onCambioBodega = vi.fn()
    montar(<OtrasUbicaciones onCambioBodega={onCambioBodega} />)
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
    montar(<OtrasUbicaciones onCambioBodega={onCambioBodega} />)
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
    montar(<OtrasUbicaciones />)
    const casa = (await screen.findByText('Casa')).closest('li')
    await userEvent.click(within(casa).getByRole('button', { name: 'Dejar huevo' }))
    const dialogo = screen.getByRole('dialog')
    await userEvent.type(within(dialogo).getByLabelText('Canastas'), '5')
    await userEvent.click(within(dialogo).getByLabelText(/De la bodega principal/))
    await userEvent.click(within(dialogo).getByRole('button', { name: 'Dejar huevo' }))
    expect(await within(dialogo).findByRole('alert')).toHaveTextContent('Stock insuficiente')
  })

  describe('vender desde aquí', () => {
    const abrir = async () => {
      montar(<OtrasUbicaciones />)
      const casa = (await screen.findByText('Casa')).closest('li')
      await userEvent.click(within(casa).getByRole('button', { name: 'Vender desde aquí' }))
      return screen.getByRole('dialog')
    }

    it('no se ofrece en una ubicación vacía', async () => {
      montar(<OtrasUbicaciones />)
      const vacia = (await screen.findByText('Minibodega')).closest('li')
      expect(within(vacia).getByRole('button', { name: 'Vender desde aquí' })).toBeDisabled()
    })

    it('la venta de la bodega sigue en Ventas con la ubicación elegida', async () => {
      const dialogo = await abrir()
      await userEvent.click(within(dialogo).getByRole('button', { name: /Venta de la bodega/ }))
      expect(screen.getByText('En /ventas?desde=1')).toBeInTheDocument()
    })

    it('la venta a un mayorista sigue en Mayoristas con la ubicación elegida', async () => {
      const dialogo = await abrir()
      await userEvent.click(within(dialogo).getByRole('button', { name: /Venta a un mayorista/ }))
      expect(screen.getByText('En /mayoristas?desde=1')).toBeInTheDocument()
    })

    it('lo que sacó la ruta se anota como carga del carro de hoy', async () => {
      registrarEnCarroRuta.mockResolvedValue({})
      const dialogo = await abrir()
      await userEvent.click(within(dialogo).getByRole('button', { name: /La ruta sacó de aquí/ }))
      expect(within(dialogo).getByText('Hay 12 de AA en Casa')).toBeInTheDocument()
      await userEvent.type(within(dialogo).getByLabelText('Canastas'), '10')
      await userEvent.click(
        within(dialogo).getByRole('button', { name: 'Anotar en el carro de la ruta' }),
      )

      expect(registrarEnCarroRuta).toHaveBeenCalledWith('2026-11-01', {
        tipo: 'CARGA',
        tipoProducto: 'AA',
        cantidad: 10,
        ubicacionId: 1,
      })
      expect(
        await screen.findByText(/Anotado en el carro de la ruta: 10 AA de Casa/),
      ).toBeInTheDocument()
    })

    it('sin jornada abierta no deja anotar lo de la ruta', async () => {
      obtenerEstadoJornadas.mockResolvedValue({ abierta: null })
      const dialogo = await abrir()
      expect(within(dialogo).getByRole('button', { name: /La ruta sacó de aquí/ })).toBeDisabled()
    })
  })
})
