import { render, screen, waitFor, within } from '@testing-library/react'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import Liquidacion from './Liquidacion'
import { armarPasos } from '../utils/pasosLiquidacion'
import userEvent from '@testing-library/user-event'
import { fechasHojaLiquidacion, obtenerHojaLiquidacion } from '../api/hojaLiquidacionApi'

vi.mock('../api/jornadasApi', () => ({
  obtenerEstadoJornadas: vi.fn().mockResolvedValue({
    abierta: { id: 1, fecha: '2026-12-07' },
    enCierre: null,
  }),
}))
vi.mock('../api/hojaLiquidacionApi', () => ({
  obtenerHojaLiquidacion: vi.fn(),
  fechasHojaLiquidacion: vi.fn(),
}))
// Los bloques tienen sus propios tests: aquí solo importa el orden y el estado de los pasos
const { bloque } = vi.hoisted(() => ({
  bloque: (nombre) =>
    function Bloque() {
      return <section aria-label={nombre}>{nombre}</section>
    },
}))
vi.mock('../components/CarroRuta', () => ({ default: bloque('carro') }))
vi.mock('../components/LiquidacionInventario', () => ({ default: bloque('inventario') }))
vi.mock('../components/HuevoDanado', () => ({ default: bloque('huevo dañado') }))
vi.mock('../components/CierreRuta', () => ({ default: bloque('cierre') }))
vi.mock('../components/RetirosDelDia', () => ({ default: bloque('retiros') }))
vi.mock('../components/MonedasDelDia', () => ({ default: bloque('monedas') }))
vi.mock('../components/BancoDia', () => ({ default: bloque('banco') }))
vi.mock('../components/HojaLiquidacion', () => ({ default: bloque('hoja') }))

const hoja = (cambios) => ({
  fecha: '2026-12-07',
  guardada: false,
  desactualizada: false,
  pendientes: [],
  ...cambios,
})

describe('armarPasos', () => {
  it('marca listos los bloques guardados y bloquea la hoja mientras falten', () => {
    const pasos = armarPasos(hoja({ pendientes: ['FIADOS_RUTA', 'BANCO'] }))
    expect(pasos.map((p) => p.estado)).toEqual([
      'opcional',
      'hecho',
      'pendiente',
      'opcional',
      'pendiente',
      'bloqueado',
    ])
  })

  it('pide volver a guardar el inventario o el banco si cambiaron después de guardarlos', () => {
    const pasos = armarPasos(hoja({ revisar: ['INVENTARIO'] }))
    expect(pasos[1].estado).toBe('revisar')
    expect(pasos[4].estado).toBe('hecho')
  })

  it('pide volver a guardar la hoja si cambió algo después', () => {
    expect(armarPasos(hoja({ guardada: true, desactualizada: true }))[5].estado).toBe('revisar')
    expect(armarPasos(hoja({ guardada: true }))[5].estado).toBe('hecho')
  })
})

describe('Liquidacion por pasos', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    fechasHojaLiquidacion.mockResolvedValue([])
  })

  it('deja ver la liquidación de un día anterior, solo para consultar', async () => {
    fechasHojaLiquidacion.mockResolvedValue(['2026-12-07', '2026-12-05', '2026-12-04'])
    obtenerHojaLiquidacion.mockImplementation((f) => Promise.resolve(hoja({ fecha: f })))
    render(<Liquidacion />)

    const selector = await screen.findByLabelText('Ver un día anterior')
    // La hoja de hoy no está en la lista: ya se está viendo
    expect(
      within(selector).queryByRole('option', { name: /7 de diciembre/ }),
    ).not.toBeInTheDocument()
    await userEvent.selectOptions(selector, '2026-12-05')

    expect(obtenerHojaLiquidacion).toHaveBeenCalledWith('2026-12-05')
    expect(screen.getByText(/Estás viendo un día ya cerrado/)).toBeInTheDocument()
    await userEvent.click(screen.getByRole('button', { name: 'Volver a la hoja actual' }))
    expect(screen.queryByText(/Estás viendo un día ya cerrado/)).not.toBeInTheDocument()
    expect(selector).toHaveValue('')
  })

  it('muestra los pasos en orden y señala el siguiente que falta', async () => {
    obtenerHojaLiquidacion.mockResolvedValue(hoja({ pendientes: ['FIADOS_RUTA', 'BANCO'] }))
    render(<Liquidacion />)

    const titulos = await screen.findAllByRole('heading', { level: 2 })
    expect(titulos.map((t) => t.textContent)).toEqual([
      'Paso 1 · 🚚 Carro de la ruta',
      'Paso 2 · 🥚 Inventario',
      'Paso 3 · 🛵 Cierre de la ruta',
      'Paso 4 · 💸 Retiros, pagos y monedas',
      'Paso 5 · 🏦 Banco',
      'Paso 6 · 📒 Hoja de liquidación',
    ])
    const resumen = screen.getByRole('navigation', { name: 'Pasos de la liquidación' })
    // Mientras llega la hoja todo figura pendiente: se espera al estado real
    await waitFor(() =>
      expect(within(resumen).getByText(/sigue con el/)).toHaveTextContent('sigue con el paso 3'),
    )
    expect(within(resumen).getByRole('progressbar')).toHaveAttribute('aria-valuenow', '1')
    expect(within(resumen).getByRole('link', { current: 'step' })).toHaveAttribute(
      'href',
      '#paso-3',
    )
    expect(
      within(screen.getByRole('region', { name: /Paso 3/ })).getByText('Sigue este'),
    ).toBeInTheDocument()
    // El huevo dañado se anota junto al conteo del inventario
    const paso2 = screen.getByRole('region', { name: /Paso 2/ })
    expect(within(paso2).getByRole('region', { name: 'inventario' })).toBeInTheDocument()
    expect(within(paso2).getByRole('region', { name: 'huevo dañado' })).toBeInTheDocument()
    // Las monedas se anotan con los retiros, antes de guardar el banco
    const paso4 = screen.getByRole('region', { name: /Paso 4/ })
    expect(within(paso4).getByRole('region', { name: 'retiros' })).toBeInTheDocument()
    expect(within(paso4).getByRole('region', { name: 'monedas' })).toBeInTheDocument()
  })

  it('con todo guardado avisa que la liquidación está completa', async () => {
    obtenerHojaLiquidacion.mockResolvedValue(hoja({ guardada: true }))
    render(<Liquidacion />)
    expect(await screen.findByText(/liquidación completa/)).toBeInTheDocument()
    expect(screen.queryByText('Sigue este')).not.toBeInTheDocument()
  })
})
