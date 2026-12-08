import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import LiquidacionInventario from './LiquidacionInventario'
import { guardarLiquidacionInventario, obtenerLiquidacionInventario } from '../api/liquidacionApi'

vi.mock('../api/liquidacionApi', () => ({
  obtenerLiquidacionInventario: vi.fn(),
  guardarLiquidacionInventario: vi.fn(),
}))

const linea = (tipo, sistema, ubicaciones, precioBase) => ({
  tipo,
  sistema,
  contado: null,
  diferencia: null,
  ubicaciones,
  canastas: sistema + ubicaciones,
  precioBase,
  valor: (sistema + ubicaciones) * precioBase,
})

const PROPUESTA = {
  fecha: '2026-11-01',
  guardada: false,
  editable: true,
  lineas: [
    linea('EXTRA', 645, 3, 16500),
    linea('AA', 100, 0, 15000),
    linea('A', 0, 0, 0),
    linea('B', 0, 0, 0),
  ],
  excepciones: [],
  total: 0,
}

describe('LiquidacionInventario', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    obtenerLiquidacionInventario.mockResolvedValue(PROPUESTA)
  })

  it('calcula en vivo el arqueo, las excepciones y el total como en el cuaderno', async () => {
    render(<LiquidacionInventario fecha="2026-11-01" />)
    const contadoExtra = await screen.findByLabelText(
      'Canastas EXTRA contadas en la bodega a precio normal',
    )
    await userEvent.type(contadoExtra, '640')
    expect(screen.getByText('-5')).toBeInTheDocument()
    expect(screen.getByText('643')).toBeInTheDocument()

    await userEvent.click(screen.getByRole('button', { name: '+ Precio especial' }))
    await userEvent.type(screen.getByLabelText('Canastas del precio especial 1'), '19')
    await userEvent.type(screen.getByLabelText('Precio especial 1'), '16.000')

    // Las 19 especiales se suman a las 640 normales: 659 contadas (+14), 662 con otras ubicaciones
    expect(screen.getByText('+ 19 especiales = 659')).toBeInTheDocument()
    expect(screen.getByText('+14')).toBeInTheDocument()
    // 643 × 16.500 + 19 × 16.000 = 10.913.500; AA 100 × 15.000 = 1.500.000
    expect(screen.getByText('$ 10.913.500')).toBeInTheDocument()
    expect(screen.getByText('$ 12.413.500')).toBeInTheDocument()
  })

  it('envía el conteo, los precios y las excepciones', async () => {
    guardarLiquidacionInventario.mockResolvedValue({ ...PROPUESTA, guardada: true })
    render(<LiquidacionInventario fecha="2026-11-01" />)
    await userEvent.type(
      await screen.findByLabelText('Canastas AA contadas en la bodega a precio normal'),
      '99.5',
    )
    await userEvent.click(screen.getByRole('button', { name: '+ Precio especial' }))
    await userEvent.type(screen.getByLabelText('Canastas del precio especial 1'), '1')
    await userEvent.type(screen.getByLabelText('Precio especial 1'), '16.000')
    await userEvent.click(screen.getByRole('button', { name: 'Guardar liquidación' }))

    expect(guardarLiquidacionInventario).toHaveBeenCalledWith('2026-11-01', {
      lineas: [
        { tipo: 'EXTRA', contado: null, precioBase: 16500 },
        { tipo: 'AA', contado: 99.5, precioBase: 15000 },
        { tipo: 'A', contado: null, precioBase: 0 },
        { tipo: 'B', contado: null, precioBase: 0 },
      ],
      excepciones: [{ tipo: 'EXTRA', cantidad: 1, precio: 16000 }],
    })
    expect(await screen.findByText('Inventario liquidado y guardado')).toBeInTheDocument()
  })

  it('200 a precio normal + 35 a otro precio cuadra con 235 en la app y envía el total', async () => {
    obtenerLiquidacionInventario.mockResolvedValue({
      ...PROPUESTA,
      lineas: [linea('EXTRA', 235, 0, 16500), ...PROPUESTA.lineas.slice(1)],
    })
    guardarLiquidacionInventario.mockResolvedValue({ ...PROPUESTA, guardada: true })
    render(<LiquidacionInventario fecha="2026-11-01" />)
    await userEvent.type(
      await screen.findByLabelText('Canastas EXTRA contadas en la bodega a precio normal'),
      '200',
    )
    await userEvent.click(screen.getByRole('button', { name: '+ Precio especial' }))
    await userEvent.type(screen.getByLabelText('Canastas del precio especial 1'), '35')
    await userEvent.type(screen.getByLabelText('Precio especial 1'), '15.800')

    expect(screen.getByRole('row', { name: /^EXTRA/ })).toHaveTextContent('Cuadra')
    await userEvent.click(screen.getByRole('button', { name: 'Guardar liquidación' }))
    expect(guardarLiquidacionInventario.mock.calls[0][1].lineas[0]).toEqual({
      tipo: 'EXTRA',
      contado: 235,
      precioBase: 16500,
    })
  })

  it('al abrir una liquidación guardada muestra solo lo de precio normal', async () => {
    obtenerLiquidacionInventario.mockResolvedValue({
      ...PROPUESTA,
      guardada: true,
      lineas: [{ ...linea('EXTRA', 235, 0, 16500), contado: 235 }, ...PROPUESTA.lineas.slice(1)],
      excepciones: [{ tipo: 'EXTRA', cantidad: 35, precio: 15800, valor: 553000 }],
    })
    render(<LiquidacionInventario fecha="2026-11-01" />)
    expect(
      await screen.findByLabelText('Canastas EXTRA contadas en la bodega a precio normal'),
    ).toHaveValue(200)
    expect(screen.getByText('+ 35 especiales = 235')).toBeInTheDocument()
  })

  it('no envía más canastas especiales que canastas', async () => {
    render(<LiquidacionInventario fecha="2026-11-01" />)
    await screen.findByLabelText('Canastas A contadas en la bodega a precio normal')
    await userEvent.click(screen.getByRole('button', { name: '+ Precio especial' }))
    await userEvent.selectOptions(screen.getByLabelText('Tipo del precio especial 1'), 'A')
    await userEvent.type(screen.getByLabelText('Canastas del precio especial 1'), '2')
    await userEvent.type(screen.getByLabelText('Precio especial 1'), '1000')
    await userEvent.click(screen.getByRole('button', { name: 'Guardar liquidación' }))

    expect(guardarLiquidacionInventario).not.toHaveBeenCalled()
    expect(screen.getByRole('alert')).toHaveTextContent('A')
  })

  it('una jornada cerrada sin liquidación solo se consulta', async () => {
    obtenerLiquidacionInventario.mockResolvedValue({ ...PROPUESTA, editable: false })
    render(<LiquidacionInventario fecha="2026-10-01" />)
    expect(
      await screen.findByText('No se guardó la liquidación del inventario de este día.'),
    ).toBeInTheDocument()
    expect(
      screen.getByLabelText('Canastas EXTRA contadas en la bodega a precio normal'),
    ).toBeDisabled()
    expect(screen.queryByRole('button', { name: /Guardar/ })).not.toBeInTheDocument()
  })

  it('avisa si el inventario cambió después de guardar y al recargar conserva lo escrito', async () => {
    obtenerLiquidacionInventario.mockResolvedValue({ ...PROPUESTA, guardada: true })
    const { rerender } = render(<LiquidacionInventario fecha="2026-11-01" version={0} />)
    const contado = await screen.findByLabelText(
      'Canastas EXTRA contadas en la bodega a precio normal',
    )
    expect(screen.queryByText(/Cambió el inventario/)).not.toBeInTheDocument()
    await userEvent.type(contado, '640')

    // Llegaron 550 AA a otra ubicación: el servidor responde con el stock actual
    obtenerLiquidacionInventario.mockResolvedValue({
      ...PROPUESTA,
      guardada: true,
      desactualizada: true,
      lineas: [PROPUESTA.lineas[0], linea('AA', 100, 550, 15000), ...PROPUESTA.lineas.slice(2)],
    })
    rerender(<LiquidacionInventario fecha="2026-11-01" version={1} />)

    expect(await screen.findByText(/Cambió el inventario después de guardar/)).toBeInTheDocument()
    expect(screen.getByRole('row', { name: /^AA/ })).toHaveTextContent('550')
    expect(
      screen.getByLabelText('Canastas EXTRA contadas en la bodega a precio normal'),
    ).toHaveValue(640)
  })
})
