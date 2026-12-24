import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import Inventario from './Inventario'
import { obtenerInventario } from '../api/inventarioApi'

vi.mock('../api/inventarioApi', () => ({
  obtenerInventario: vi.fn(),
  cargarInventarioBulk: vi.fn(),
  ajustarInventario: vi.fn(),
}))
// Los bloques tienen sus propios tests: aquí solo importa que la página se actualice
const { montajes } = vi.hoisted(() => ({ montajes: { ubicaciones: 0 } }))
vi.mock('../components/OtrasUbicaciones', async () => {
  const { useEffect } = await import('react')
  return {
    default: function Ubicaciones() {
      useEffect(() => {
        montajes.ubicaciones += 1
      }, [])
      return null
    },
  }
})
vi.mock('../components/HuevoDanado', () => ({
  default: ({ onCambio }) => <button onClick={onCambio}>anotar de prueba</button>,
}))

describe('Inventario', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    montajes.ubicaciones = 0
  })

  it('al anotar huevo dañado actualiza el stock y las otras ubicaciones', async () => {
    obtenerInventario.mockResolvedValue({ stockExtra: 50, stockAA: 0, stockA: 0, stockB: 0 })
    render(<Inventario />)
    expect(await screen.findByText('50')).toBeInTheDocument()

    await userEvent.click(screen.getByRole('button', { name: /Huevo dañado/ }))
    obtenerInventario.mockResolvedValue({ stockExtra: 47.5, stockAA: 0, stockA: 0, stockB: 0 })
    await userEvent.click(screen.getByRole('button', { name: 'anotar de prueba' }))

    expect(await screen.findByText('47.5')).toBeInTheDocument()
    await waitFor(() => expect(montajes.ubicaciones).toBe(2))
    // Sigue en la misma pestaña, para anotar otro
    expect(screen.getByRole('button', { name: 'anotar de prueba' })).toBeInTheDocument()
  })
})
