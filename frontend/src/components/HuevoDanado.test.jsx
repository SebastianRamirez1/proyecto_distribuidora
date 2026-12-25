import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import HuevoDanado from './HuevoDanado'
import { anotarMerma, anularMerma, mermasPorFecha } from '../api/mermasApi'
import { listarUbicaciones } from '../api/ubicacionesApi'

vi.mock('../api/mermasApi', () => ({
  mermasPorFecha: vi.fn(),
  anotarMerma: vi.fn(),
  anularMerma: vi.fn(),
}))
vi.mock('../api/ubicacionesApi', () => ({ listarUbicaciones: vi.fn() }))

const FECHA = '2026-12-24'
const merma = (cambios) => ({
  id: 1,
  motivo: 'ROTO',
  tipoProducto: 'EXTRA',
  cantidad: 2,
  ubicacionId: null,
  nota: null,
  ...cambios,
})

describe('HuevoDanado', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    mermasPorFecha.mockResolvedValue([])
    listarUbicaciones.mockResolvedValue([])
    anotarMerma.mockResolvedValue({})
    anularMerma.mockResolvedValue()
  })

  it('anota huevo podrido de la bodega y avisa para recargar el inventario', async () => {
    const onCambio = vi.fn()
    render(<HuevoDanado fecha={FECHA} onCambio={onCambio} />)
    await screen.findByText('Nada anotado este día')
    // Sin otras ubicaciones siempre es la bodega: no se pregunta
    expect(screen.queryByLabelText('Sale de')).not.toBeInTheDocument()

    await userEvent.selectOptions(screen.getByLabelText('¿Qué pasó?'), 'PODRIDO')
    await userEvent.selectOptions(screen.getByLabelText('Tipo de huevo'), 'AA')
    await userEvent.type(screen.getByLabelText('Canastas'), '3')
    await userEvent.type(screen.getByLabelText('Nota (opcional)'), ' Llegó así ')
    mermasPorFecha.mockResolvedValue([
      merma({ motivo: 'PODRIDO', tipoProducto: 'AA', cantidad: 3, nota: 'Llegó así' }),
    ])
    await userEvent.click(screen.getByRole('button', { name: 'Sacar del inventario' }))

    expect(anotarMerma).toHaveBeenCalledWith(FECHA, {
      motivo: 'PODRIDO',
      tipoProducto: 'AA',
      cantidad: 3,
      nota: 'Llegó así',
    })
    expect(await screen.findByText('Salió podrido: 3 canastas AA')).toBeInTheDocument()
    expect(onCambio).toHaveBeenCalled()
  })

  it('el que repone el proveedor entra al inventario, sin deuda', async () => {
    listarUbicaciones.mockResolvedValue([
      { id: 7, nombre: 'Minibodega', activa: true },
      { id: 8, nombre: 'Casa vieja', activa: false },
    ])
    render(<HuevoDanado fecha={FECHA} />)
    await userEvent.selectOptions(await screen.findByLabelText('¿Qué pasó?'), 'REPUESTO')
    expect(screen.getByText(/Entra al inventario sin deuda nueva/)).toBeInTheDocument()

    const destino = await screen.findByLabelText('Entra a')
    expect(destino).not.toHaveTextContent('Casa vieja')
    await userEvent.selectOptions(destino, 'Minibodega')
    await userEvent.type(screen.getByLabelText('Canastas'), '4')
    await userEvent.click(screen.getByRole('button', { name: 'Sumar al inventario' }))

    expect(anotarMerma).toHaveBeenCalledWith(FECHA, {
      motivo: 'REPUESTO',
      tipoProducto: 'EXTRA',
      cantidad: 4,
      ubicacionId: 7,
    })
  })

  it('las medias canastas se piden y se muestran como medias', async () => {
    mermasPorFecha.mockResolvedValue([
      merma({ tipoProducto: 'EXTRA_MEDIA', cantidad: 1 }),
      merma({ id: 2, tipoProducto: 'AA_MEDIA', cantidad: 3, motivo: 'CAMBIO_CLIENTE' }),
    ])
    render(<HuevoDanado fecha={FECHA} />)
    expect(await screen.findByText('Se rompió: 1 media canasta EXTRA')).toBeInTheDocument()
    expect(screen.getByText('Se lo cambié a un cliente: 3 medias canastas AA')).toBeInTheDocument()

    await userEvent.selectOptions(screen.getByLabelText('Tipo de huevo'), 'EXTRA_MEDIA')
    expect(screen.getByLabelText('Medias canastas')).toBeInTheDocument()
  })

  it('muestra el error del servidor y conserva lo escrito', async () => {
    anotarMerma.mockRejectedValue(new Error('Stock insuficiente para EXTRA'))
    render(<HuevoDanado fecha={FECHA} />)
    await screen.findByText('Nada anotado este día')
    await userEvent.type(screen.getByLabelText('Canastas'), '900')
    await userEvent.click(screen.getByRole('button', { name: 'Sacar del inventario' }))

    expect(await screen.findByText('Stock insuficiente para EXTRA')).toBeInTheDocument()
    expect(screen.getByLabelText('Canastas')).toHaveValue(900)
  })

  it('si se guardó pero falla la recarga, vacía el formulario para no anotarlo dos veces', async () => {
    const onCambio = vi.fn()
    render(<HuevoDanado fecha={FECHA} onCambio={onCambio} />)
    await screen.findByText('Nada anotado este día')
    mermasPorFecha.mockRejectedValue(new Error('Sin conexión'))
    await userEvent.type(screen.getByLabelText('Canastas'), '2')
    await userEvent.click(screen.getByRole('button', { name: 'Sacar del inventario' }))

    expect(await screen.findByText('Sin conexión')).toBeInTheDocument()
    expect(anotarMerma).toHaveBeenCalledTimes(1)
    expect(screen.getByLabelText('Canastas')).toHaveValue(null)
    // El inventario sí cambió: el resto de la página se actualiza igual
    expect(onCambio).toHaveBeenCalled()
  })

  it('anula tras confirmar, diciendo qué pasa con el huevo', async () => {
    listarUbicaciones.mockResolvedValue([{ id: 7, nombre: 'Minibodega', activa: true }])
    mermasPorFecha.mockResolvedValue([merma({ ubicacionId: 7 })])
    const confirmar = vi.spyOn(window, 'confirm').mockReturnValueOnce(false)
    render(<HuevoDanado fecha={FECHA} />)
    const boton = await screen.findByRole('button', {
      name: 'Anular: Se rompió: 2 canastas EXTRA · Minibodega',
    })

    await userEvent.click(boton)
    expect(confirmar.mock.calls[0][0]).toContain('El huevo vuelve al inventario')
    expect(anularMerma).not.toHaveBeenCalled()

    confirmar.mockReturnValueOnce(true)
    await userEvent.click(boton)
    expect(anularMerma).toHaveBeenCalledWith(1)
  })

  it('en un día cerrado solo se consulta', async () => {
    mermasPorFecha.mockResolvedValue([merma()])
    render(<HuevoDanado fecha={FECHA} editable={false} />)
    expect(await screen.findByText('Se rompió: 2 canastas EXTRA')).toBeInTheDocument()
    expect(screen.queryByRole('button')).not.toBeInTheDocument()
  })
})
