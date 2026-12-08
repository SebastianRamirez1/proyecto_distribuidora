import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import CarroRuta from './CarroRuta'
import { anularDelCarroRuta, obtenerCarroRuta, registrarEnCarroRuta } from '../api/rutaApi'
import { listarUbicaciones } from '../api/ubicacionesApi'

vi.mock('../api/rutaApi', () => ({
  obtenerCarroRuta: vi.fn(),
  registrarEnCarroRuta: vi.fn(),
  anularDelCarroRuta: vi.fn(),
}))
vi.mock('../api/ubicacionesApi', () => ({ listarUbicaciones: vi.fn() }))

const FECHA = '2026-12-07'
const MINIBODEGA = {
  id: 7,
  nombre: 'Minibodega',
  activa: true,
  stockExtra: 0,
  stockAA: 12,
  stockA: 0,
  stockB: 0,
}
const VACIO = {
  fecha: FECHA,
  editable: true,
  movimientos: [],
  resumen: ['EXTRA', 'AA', 'A', 'B'].map((t) => ({
    tipoProducto: t,
    cargado: 0,
    devuelto: 0,
    vendido: 0,
  })),
}
const CON_CARGA = {
  ...VACIO,
  movimientos: [
    {
      id: 1,
      tipo: 'CARGA',
      ubicacionId: null,
      tipoProducto: 'AA',
      cantidad: 30,
      paraSiguiente: false,
    },
    {
      id: 2,
      tipo: 'DEVOLUCION',
      ubicacionId: 7,
      tipoProducto: 'AA',
      cantidad: 4,
      paraSiguiente: false,
    },
  ],
  resumen: VACIO.resumen.map((r) =>
    r.tipoProducto === 'AA' ? { ...r, cargado: 30, devuelto: 4, vendido: 26 } : r,
  ),
}

describe('CarroRuta', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    listarUbicaciones.mockResolvedValue([
      MINIBODEGA,
      { ...MINIBODEGA, id: 8, nombre: 'Vieja', activa: false },
    ])
  })

  it('muestra lo vendido en ruta por tipo y de dónde salió y a dónde volvió el huevo', async () => {
    obtenerCarroRuta.mockResolvedValue(CON_CARGA)
    render(<CarroRuta fecha={FECHA} />)

    const fila = await screen.findByRole('row', { name: /AA/ })
    expect(fila).toHaveTextContent('30')
    expect(fila).toHaveTextContent('26')
    expect(screen.getByText('Cargó 30 AA desde Bodega principal')).toBeInTheDocument()
    expect(screen.getByText('Devolvió 4 AA a Minibodega')).toBeInTheDocument()
  })

  it('carga desde otra ubicación y devuelve a la bodega principal', async () => {
    obtenerCarroRuta.mockResolvedValue(VACIO)
    registrarEnCarroRuta.mockResolvedValue(CON_CARGA)
    const onCambio = vi.fn()
    render(<CarroRuta fecha={FECHA} onCambio={onCambio} />)

    const origen = await screen.findByLabelText('Sale de')
    expect(screen.queryByRole('option', { name: /Vieja/ })).not.toBeInTheDocument()
    expect(screen.getByRole('option', { name: '📦 Minibodega (12 canastas)' })).toBeInTheDocument()
    await userEvent.selectOptions(origen, '7')
    await userEvent.type(screen.getByLabelText('Canastas'), '10')
    await userEvent.click(screen.getByRole('button', { name: 'Cargar' }))

    expect(registrarEnCarroRuta).toHaveBeenCalledWith(FECHA, {
      tipo: 'CARGA',
      tipoProducto: 'AA',
      cantidad: 10,
      ubicacionId: 7,
    })
    await waitFor(() => expect(onCambio).toHaveBeenCalled())

    await userEvent.selectOptions(screen.getByLabelText('Movimiento'), 'DEVOLUCION')
    await userEvent.selectOptions(screen.getByLabelText('Vuelve a'), '')
    await userEvent.type(screen.getByLabelText('Canastas'), '3')
    await userEvent.click(screen.getByRole('button', { name: 'Devolver' }))
    expect(registrarEnCarroRuta).toHaveBeenLastCalledWith(FECHA, {
      tipo: 'DEVOLUCION',
      tipoProducto: 'AA',
      cantidad: 3,
    })
  })

  it('anula un movimiento y muestra el error del servidor si no se puede', async () => {
    obtenerCarroRuta.mockResolvedValue(CON_CARGA)
    anularDelCarroRuta.mockRejectedValue(new Error('Esa carga ya tiene devoluciones'))
    render(<CarroRuta fecha={FECHA} />)

    await userEvent.click(
      await screen.findByRole('button', { name: 'Anular: Cargó 30 AA desde Bodega principal' }),
    )
    expect(anularDelCarroRuta).toHaveBeenCalledWith(1)
    expect(await screen.findByText('Esa carga ya tiene devoluciones')).toBeInTheDocument()
  })

  it('con la jornada cerrada solo se consulta', async () => {
    obtenerCarroRuta.mockResolvedValue({ ...CON_CARGA, editable: false })
    render(<CarroRuta fecha={FECHA} />)

    await screen.findByText('Cargó 30 AA desde Bodega principal')
    expect(screen.queryByLabelText('Sale de')).not.toBeInTheDocument()
    expect(screen.queryByRole('button', { name: /Anular/ })).not.toBeInTheDocument()
  })

  it('carga para mañana y deja el sobrante en el carro', async () => {
    obtenerCarroRuta.mockResolvedValue(VACIO)
    registrarEnCarroRuta.mockResolvedValue({
      ...VACIO,
      movimientos: [
        {
          id: 3,
          tipo: 'CARGA',
          ubicacionId: null,
          tipoProducto: 'AA',
          cantidad: 40,
          paraSiguiente: true,
        },
        {
          id: 4,
          tipo: 'DEVOLUCION',
          ubicacionId: null,
          tipoProducto: 'AA',
          cantidad: 2,
          paraSiguiente: true,
        },
      ],
    })
    render(<CarroRuta fecha={FECHA} />)

    await userEvent.selectOptions(await screen.findByLabelText('Para la ruta de'), 'MANANA')
    await userEvent.type(screen.getByLabelText('Canastas'), '40')
    await userEvent.click(screen.getByRole('button', { name: 'Cargar' }))
    expect(registrarEnCarroRuta).toHaveBeenCalledWith(FECHA, {
      tipo: 'CARGA',
      tipoProducto: 'AA',
      cantidad: 40,
      paraSiguiente: true,
    })
    expect(
      await screen.findByText('Cargó 40 AA para mañana desde Bodega principal'),
    ).toBeInTheDocument()
    expect(screen.getByText('Dejó 2 AA en el carro para mañana')).toBeInTheDocument()

    await userEvent.selectOptions(screen.getByLabelText('Movimiento'), 'DEVOLUCION')
    expect(screen.queryByLabelText('Para la ruta de')).not.toBeInTheDocument()
    await userEvent.selectOptions(screen.getByLabelText('Vuelve a'), 'CARRO')
    await userEvent.type(screen.getByLabelText('Canastas'), '2')
    await userEvent.click(screen.getByRole('button', { name: 'Devolver' }))
    expect(registrarEnCarroRuta).toHaveBeenLastCalledWith(FECHA, {
      tipo: 'DEVOLUCION',
      tipoProducto: 'AA',
      cantidad: 2,
      paraSiguiente: true,
    })
  })
})
