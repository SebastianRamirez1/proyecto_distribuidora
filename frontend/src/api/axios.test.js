import { afterEach, beforeEach, describe, expect, it } from 'vitest'
import api from './axios'

// Ejecuta los interceptores registrados sin hacer peticiones reales.
const interceptorRequest = () => api.interceptors.request.handlers[0].fulfilled
const interceptorError = () => api.interceptors.response.handlers[0].rejected

describe('cliente HTTP (axios)', () => {
  it('agrega el token JWT guardado en cada petición', () => {
    localStorage.setItem('dist_token', 'abc.def.ghi')

    const config = interceptorRequest()({ headers: {} })

    expect(config.headers.Authorization).toBe('Bearer abc.def.ghi')
  })

  it('no agrega cabecera si no hay sesión', () => {
    const config = interceptorRequest()({ headers: {} })

    expect(config.headers.Authorization).toBeUndefined()
  })

  it('usa el mensaje de error del backend', async () => {
    const err = { response: { status: 400, data: { mensaje: 'Stock insuficiente' } } }

    await expect(interceptorError()(err)).rejects.toThrow('Stock insuficiente')
  })

  it('da un mensaje genérico si no hay respuesta del servidor', async () => {
    await expect(interceptorError()({})).rejects.toThrow('Error de conexión con el servidor')
  })

  describe('cuando la sesión expira (401)', () => {
    const ubicacionOriginal = window.location

    beforeEach(() => {
      // jsdom no navega: se reemplaza location para observar la redirección.
      Object.defineProperty(window, 'location', { value: { href: '/' }, writable: true })
    })

    afterEach(() => {
      Object.defineProperty(window, 'location', { value: ubicacionOriginal, writable: true })
    })

    it('borra la sesión y redirige al login', async () => {
      localStorage.setItem('dist_token', 'expirado')
      localStorage.setItem('dist_user', 'admin')

      await expect(interceptorError()({ response: { status: 401 } })).rejects.toThrow(
        'Sesión expirada',
      )

      expect(localStorage.getItem('dist_token')).toBeNull()
      expect(localStorage.getItem('dist_user')).toBeNull()
      expect(window.location.href).toBe('/login')
    })
  })
})
