import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import CierreRuta from './CierreRuta'
import {
  cambiarEstadoBarrioRuta,
  crearBarrioRuta,
  guardarCierreRuta,
  obtenerBarriosRuta,
  obtenerCierreRuta,
} from '../api/rutaApi'

vi.mock('../api/rutaApi', () => ({
  obtenerBarriosRuta: vi.fn(),
  crearBarrioRuta: vi.fn(),
  cambiarEstadoBarrioRuta: vi.fn(),
  obtenerCierreRuta: vi.fn(),
  guardarCierreRuta: vi.fn(),
}))

const BARRIOS = [
  { id: 1, nombre: 'Norte', activo: true },
  { id: 2, nombre: 'Sur', activo: true },
]

const PROPUESTA = {
  fecha: '2026-11-01',
  guardado: false,
  editable: true,
  fiados: [
    { barrioId: 1, barrio: 'Norte', total: 1200000 },
    { barrioId: 2, barrio: 'Sur', total: 0 },
  ],
  totalFiados: 1200000,
  efectivo: 0,
  transferencias: 0,
  reguero: 0,
}

describe('CierreRuta', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    obtenerCierreRuta.mockResolvedValue(PROPUESTA)
    obtenerBarriosRuta.mockResolvedValue(BARRIOS)
  })

  it('arrastra los fiados, suma en vivo y envía los totales de la ruta', async () => {
    guardarCierreRuta.mockResolvedValue({ ...PROPUESTA, guardado: true })
    render(<CierreRuta fecha="2026-11-01" />)

    expect(await screen.findByLabelText('Norte')).toHaveValue('1.200.000')
    await userEvent.type(screen.getByLabelText('Sur'), '800.000')
    expect(screen.getByText('$ 2.000.000')).toBeInTheDocument()

    await userEvent.type(screen.getByLabelText(/Efectivo neto/), '3.500.000')
    await userEvent.type(screen.getByLabelText(/Transferencias/), '400000')
    await userEvent.type(screen.getByLabelText(/Reguero/), '50.000')
    await userEvent.click(screen.getByRole('button', { name: 'Guardar cierre de ruta' }))

    expect(guardarCierreRuta).toHaveBeenCalledWith('2026-11-01', {
      fiados: [
        { barrioId: 1, total: 1200000 },
        { barrioId: 2, total: 800000 },
      ],
      efectivo: 3500000,
      transferencias: 400000,
      reguero: 50000,
    })
    expect(await screen.findByText('Cierre de la ruta guardado')).toBeInTheDocument()
  })

  it('agregar un barrio lo suma al cierre y desactivarlo lo quita', async () => {
    crearBarrioRuta.mockResolvedValue({ id: 3, nombre: 'Centro', activo: true })
    cambiarEstadoBarrioRuta.mockResolvedValue({ id: 2, nombre: 'Sur', activo: false })
    render(<CierreRuta fecha="2026-11-01" />)
    await screen.findByLabelText('Norte')

    await userEvent.type(screen.getByLabelText('Nombre del nuevo barrio'), 'Centro')
    await userEvent.click(screen.getByRole('button', { name: '+ Agregar barrio' }))
    expect(crearBarrioRuta).toHaveBeenCalledWith('Centro')
    expect(await screen.findByLabelText('Centro')).toBeInTheDocument()

    await userEvent.click(screen.getByRole('button', { name: 'Desactivar barrio Sur' }))
    expect(cambiarEstadoBarrioRuta).toHaveBeenCalledWith(2, false)
    expect(screen.queryByLabelText('Sur')).not.toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Activar barrio Sur' })).toBeInTheDocument()
  })

  it('sin barrios abre la lista y el botón lleva al campo para agregarlos', async () => {
    obtenerCierreRuta.mockResolvedValue({ ...PROPUESTA, fiados: [], totalFiados: 0 })
    obtenerBarriosRuta.mockResolvedValue([])
    const { container } = render(<CierreRuta fecha="2026-11-01" />)

    expect(await screen.findByText('Aún no hay barrios en la ruta.')).toBeInTheDocument()
    const lista = container.querySelector('#barrios-ruta')
    expect(lista).toHaveAttribute('open')

    await userEvent.click(screen.getByRole('button', { name: 'Agregar barrios' }))
    await waitFor(() => expect(screen.getByLabelText('Nombre del nuevo barrio')).toHaveFocus())
  })

  it('con barrios activos la lista de barrios empieza cerrada', async () => {
    const { container } = render(<CierreRuta fecha="2026-11-01" />)
    await screen.findByLabelText('Norte')
    expect(container.querySelector('#barrios-ruta')).not.toHaveAttribute('open')
  })

  it('una jornada cerrada sin cierre solo se consulta', async () => {
    obtenerCierreRuta.mockResolvedValue({ ...PROPUESTA, editable: false })
    render(<CierreRuta fecha="2026-10-01" />)
    expect(
      await screen.findByText('No se guardó el cierre de la ruta de este día.'),
    ).toBeInTheDocument()
    expect(screen.getByLabelText('Norte')).toBeDisabled()
    expect(screen.queryByRole('button', { name: /Guardar/ })).not.toBeInTheDocument()
  })
})
