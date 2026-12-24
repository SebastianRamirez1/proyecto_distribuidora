import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import MonedasDelDia from './MonedasDelDia'
import { anotarMonedas, eliminarMonedas, monedasPorFecha } from '../api/menudaApi'

vi.mock('../api/menudaApi', () => ({
  monedasPorFecha: vi.fn(),
  anotarMonedas: vi.fn(),
  eliminarMonedas: vi.fn(),
}))

const FECHA = '2026-12-24'
const PAGO = { id: 4, tipo: 'ENTRA', lugar: 'REGUERO', monto: 50000, nota: 'Tienda la 10' }
const CAMBIO = { id: 5, tipo: 'SALE', lugar: 'MENUDA_CONTADA', monto: 20000, nota: null }

describe('MonedasDelDia', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    monedasPorFecha.mockResolvedValue([])
    anotarMonedas.mockResolvedValue({})
    eliminarMonedas.mockResolvedValue()
  })

  it('anota un pago en monedas guardado en los regueros y avisa para recargar el banco', async () => {
    const onCambio = vi.fn()
    render(<MonedasDelDia fecha={FECHA} onCambio={onCambio} />)
    await screen.findByText('Sin monedas anotadas este día')

    await userEvent.selectOptions(screen.getByLabelText('Las guardé en'), 'REGUERO')
    await userEvent.type(screen.getByLabelText('Cuánto'), '50.000')
    await userEvent.type(screen.getByLabelText('Nota (opcional)'), ' Tienda la 10 ')
    monedasPorFecha.mockResolvedValue([PAGO])
    await userEvent.click(screen.getByRole('button', { name: 'Anotar monedas' }))

    expect(anotarMonedas).toHaveBeenCalledWith(FECHA, {
      tipo: 'ENTRA',
      lugar: 'REGUERO',
      monto: 50000,
      nota: 'Tienda la 10',
    })
    const item = (await screen.findByText(/Tienda la 10/)).closest('li')
    expect(item).toHaveTextContent('Las guardé en R · Regueros')
    // Esa plata sale del efectivo del día
    expect(screen.getByText('− $ 50.000')).toBeInTheDocument()
    expect(onCambio).toHaveBeenCalled()
  })

  it('un cambio de monedas por billetes explica cuándo no hay que anotarlo y no envía nota vacía', async () => {
    render(<MonedasDelDia fecha={FECHA} />)
    await screen.findByText('Sin monedas anotadas este día')

    await userEvent.selectOptions(screen.getByLabelText('¿Qué pasó?'), 'SALE')
    expect(screen.getByLabelText('Salieron de')).toBeInTheDocument()
    expect(screen.getByText(/no lo anotes: ahí se cuentan/)).toBeInTheDocument()
    await userEvent.type(screen.getByLabelText('Cuánto'), '20000')
    await userEvent.click(screen.getByRole('button', { name: 'Anotar monedas' }))

    expect(anotarMonedas).toHaveBeenCalledWith(FECHA, {
      tipo: 'SALE',
      lugar: 'MENUDA_CONTADA',
      monto: 20000,
    })
  })

  it('suma lo que entra y lo que sale para decir cuánto cambia el efectivo', async () => {
    monedasPorFecha.mockResolvedValue([PAGO, CAMBIO])
    render(<MonedasDelDia fecha={FECHA} />)
    // −50.000 del pago en monedas + 20.000 en billetes
    expect(await screen.findByText('− $ 30.000')).toBeInTheDocument()
  })

  it('pide el monto antes de enviar', async () => {
    render(<MonedasDelDia fecha={FECHA} />)
    await screen.findByText('Sin monedas anotadas este día')
    await userEvent.click(screen.getByRole('button', { name: 'Anotar monedas' }))
    expect(screen.getByText('Escribe cuánto fue en monedas')).toBeInTheDocument()
    expect(anotarMonedas).not.toHaveBeenCalled()
  })

  it('elimina tras confirmar y muestra el error del servidor', async () => {
    monedasPorFecha.mockResolvedValue([PAGO])
    eliminarMonedas.mockRejectedValue(new Error('La jornada de esa fecha ya está cerrada'))
    vi.spyOn(window, 'confirm').mockReturnValue(true)
    render(<MonedasDelDia fecha={FECHA} />)

    await userEvent.click(
      await screen.findByRole('button', { name: 'Eliminar: Me pagaron con monedas: $ 50.000' }),
    )
    expect(eliminarMonedas).toHaveBeenCalledWith(4)
    expect(await screen.findByText('La jornada de esa fecha ya está cerrada')).toBeInTheDocument()
  })

  it('en un día cerrado solo se consultan', async () => {
    monedasPorFecha.mockResolvedValue([PAGO])
    render(<MonedasDelDia fecha={FECHA} editable={false} />)
    expect(await screen.findByText(/Tienda la 10/)).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Anotar monedas' })).not.toBeInTheDocument()
    expect(screen.queryByRole('button', { name: /Eliminar/ })).not.toBeInTheDocument()
  })
})
