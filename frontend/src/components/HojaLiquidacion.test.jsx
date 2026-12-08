import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import HojaLiquidacion from './HojaLiquidacion'
import { guardarHojaLiquidacion, obtenerHojaLiquidacion } from '../api/hojaLiquidacionApi'

vi.mock('../api/hojaLiquidacionApi', () => ({
  obtenerHojaLiquidacion: vi.fn(),
  guardarHojaLiquidacion: vi.fn(),
}))

const linea = (concepto, monto, manual = false) => ({ concepto, manual, monto })

const BASE = {
  fecha: '2026-11-02',
  guardada: false,
  editable: true,
  desactualizada: false,
  lineas: [
    linea('FIADOS_BODEGA', 20000000),
    linea('FIADOS_RUTA', 30000000),
    linea('INVENTARIO', 40000000),
    linea('MENUDA_CONTADA', 0, true),
    linea('REGUERO', 0, true),
    linea('MAYORISTAS', 10000000),
    linea('BANCO', 50000000),
  ],
  total: 150000000,
  pendientes: [],
  anterior: { fecha: '2026-11-01', total: 151700000 },
  diferencia: -1700000,
  descuadre: true,
  umbral: 500000,
  regueroRuta: 45000,
}

describe('HojaLiquidacion', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    obtenerHojaLiquidacion.mockResolvedValue(BASE)
  })

  it('suma la menuda al total, compara con la hoja anterior y guarda', async () => {
    guardarHojaLiquidacion.mockResolvedValue({ ...BASE, guardada: true })
    render(<HojaLiquidacion fecha="2026-11-02" />)

    expect(await screen.findByText('$ 150.000.000')).toBeInTheDocument()
    expect(screen.getByText('Incluye el de la ruta: $ 45.000')).toBeInTheDocument()

    await userEvent.type(screen.getByLabelText(/Menuda contada/), '1.500.000')
    await userEvent.type(screen.getByLabelText(/Regueros/), '300.000')

    // 150.000.000 + 1.500.000 + 300.000 = 151.800.000; anterior 151.700.000
    expect(screen.getByText('$ 151.800.000')).toBeInTheDocument()
    expect(screen.getByText('+ $ 100.000')).toBeInTheDocument()
    expect(screen.getByRole('status')).toHaveTextContent('Cuadra con la hoja anterior')

    await userEvent.click(screen.getByRole('button', { name: 'Guardar hoja de liquidación' }))
    expect(guardarHojaLiquidacion).toHaveBeenCalledWith('2026-11-02', {
      menudaContada: 1500000,
      reguero: 300000,
    })
    expect(await screen.findByText('Hoja de liquidación guardada')).toBeInTheDocument()
  })

  it('avisa del descuadre cuando la diferencia pasa del umbral', async () => {
    render(<HojaLiquidacion fecha="2026-11-02" />)

    await userEvent.type(await screen.findByLabelText(/Menuda contada/), '0')
    await userEvent.type(screen.getByLabelText(/Regueros/), '0')

    expect(screen.getByRole('status')).toHaveTextContent('No cuadra con la hoja anterior')
  })

  it('un retiro del dueño se suma de vuelta al comparar: no es descuadre', async () => {
    obtenerHojaLiquidacion.mockResolvedValue({
      ...BASE,
      retiros: 1700000,
      explicado: [{ motivo: 'RETIROS', monto: -1700000 }],
    })
    render(<HojaLiquidacion fecha="2026-11-02" />)

    await userEvent.type(await screen.findByLabelText(/Menuda contada/), '0')
    await userEvent.type(screen.getByLabelText(/Regueros/), '0')

    // 150.000.000 − 151.700.000 anterior = −1.700.000, explicado por el retiro
    expect(screen.getByRole('row', { name: /Retiros del día/ })).toHaveTextContent('$ 1.700.000')
    expect(screen.getByRole('row', { name: /Sin explicar/ })).toHaveTextContent('$ 0')
    expect(screen.getByRole('status')).toHaveTextContent('Cuadra con la hoja anterior')
  })

  it('separa lo explicado del descuadre y dice dónde buscar', async () => {
    obtenerHojaLiquidacion.mockResolvedValue({
      ...BASE,
      umbral: 50000,
      explicado: [
        { motivo: 'GASTOS', monto: -200000 },
        { motivo: 'GANANCIA_MAYORISTAS', monto: 80000 },
      ],
      pistas: [{ tipo: 'EXTRA', canastas: -35, valor: -577500 }],
    })
    render(<HojaLiquidacion fecha="2026-11-02" />)

    await userEvent.type(await screen.findByLabelText(/Menuda contada/), '0')
    await userEvent.type(screen.getByLabelText(/Regueros/), '0')

    // Diferencia −1.700.000; explicado −200.000 + 80.000 = −120.000; sin explicar −1.580.000
    expect(screen.getByRole('row', { name: /Gastos de la caja/ })).toHaveTextContent('$ 200.000')
    expect(screen.getByRole('row', { name: /Sin explicar/ })).toHaveTextContent('$ 1.580.000')
    const estado = screen.getByRole('status')
    expect(estado).toHaveTextContent('hay $ 1.580.000 de menos')
    expect(estado).toHaveTextContent('Inventario EXTRA: faltan 35 canastas')
  })

  it('un faltante pequeño ya no se esconde bajo un umbral grande', async () => {
    obtenerHojaLiquidacion.mockResolvedValue({
      ...BASE,
      umbral: 50000,
      anterior: { ...BASE.anterior, total: 150080000 },
    })
    render(<HojaLiquidacion fecha="2026-11-02" />)

    await userEvent.type(await screen.findByLabelText(/Menuda contada/), '0')
    await userEvent.type(screen.getByLabelText(/Regueros/), '0')

    expect(screen.getByRole('status')).toHaveTextContent('hay $ 80.000 de menos')
  })

  it('propone las monedas pequeñas de la hoja anterior y las envía', async () => {
    const conEstimada = {
      ...BASE,
      lineas: [...BASE.lineas, linea('MENUDA_ESTIMADA', 0, true)],
      menudaEstimadaSugerida: 120000,
    }
    obtenerHojaLiquidacion.mockResolvedValue(conEstimada)
    guardarHojaLiquidacion.mockResolvedValue({ ...conEstimada, guardada: true })
    render(<HojaLiquidacion fecha="2026-11-02" />)

    const estimada = await screen.findByLabelText(/Monedas de \$200, \$100 y \$50/)
    expect(estimada).toHaveValue('120.000')
    await userEvent.type(screen.getByLabelText(/Menuda contada/), '1.500.000')
    await userEvent.type(screen.getByLabelText(/Regueros/), '300.000')
    // 150.000.000 + 1.500.000 + 120.000 + 300.000
    expect(screen.getByText('$ 151.920.000')).toBeInTheDocument()

    await userEvent.click(screen.getByRole('button', { name: 'Guardar hoja de liquidación' }))
    expect(guardarHojaLiquidacion).toHaveBeenCalledWith('2026-11-02', {
      menudaContada: 1500000,
      menudaEstimada: 120000,
      reguero: 300000,
    })
  })

  it('la primera vez pide escribir las monedas pequeñas', async () => {
    obtenerHojaLiquidacion.mockResolvedValue({
      ...BASE,
      lineas: [...BASE.lineas, linea('MENUDA_ESTIMADA', 0, true)],
      menudaEstimadaSugerida: null,
    })
    render(<HojaLiquidacion fecha="2026-11-02" />)

    await userEvent.type(await screen.findByLabelText(/Menuda contada/), '1.500.000')
    await userEvent.type(screen.getByLabelText(/Regueros/), '300.000')
    await userEvent.click(screen.getByRole('button', { name: 'Guardar hoja de liquidación' }))
    expect(screen.getByText(/las monedas pequeñas estimadas/)).toBeInTheDocument()
    expect(guardarHojaLiquidacion).not.toHaveBeenCalled()
  })

  it('pide guardar los bloques pendientes y no deja guardar sin ellos', async () => {
    obtenerHojaLiquidacion.mockResolvedValue({ ...BASE, pendientes: ['INVENTARIO', 'BANCO'] })
    render(<HojaLiquidacion fecha="2026-11-02" />)

    expect(
      await screen.findByText(
        'Para guardar la hoja, primero guarda la liquidación del inventario, el banco del día.',
      ),
    ).toBeInTheDocument()
    expect(screen.getAllByText('Pendiente')).toHaveLength(2)
    expect(screen.getByRole('button', { name: 'Guardar hoja de liquidación' })).toBeDisabled()
  })
})
