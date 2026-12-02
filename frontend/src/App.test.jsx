import { describe, expect, it } from 'vitest'
import { render, screen } from '@testing-library/react'
import App from './App'

describe('rutas protegidas', () => {
  it.each(['/dashboard', '/ventas', '/clientes', '/facturas'])(
    'sin sesión, %s redirige al login',
    async (ruta) => {
      window.history.pushState({}, '', ruta)

      render(<App />)

      expect(await screen.findByRole('heading', { name: 'Iniciar sesión' })).toBeInTheDocument()
      expect(window.location.pathname).toBe('/login')
    },
  )
})
