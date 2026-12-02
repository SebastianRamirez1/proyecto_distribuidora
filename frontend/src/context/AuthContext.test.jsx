import { describe, expect, it } from 'vitest'
import { act, renderHook } from '@testing-library/react'
import { AuthProvider, useAuth } from './AuthContext'

const conProvider = ({ children }) => <AuthProvider>{children}</AuthProvider>

describe('AuthContext', () => {
  it('arranca sin sesión si no hay token guardado', () => {
    const { result } = renderHook(() => useAuth(), { wrapper: conProvider })

    expect(result.current.estaAutenticado).toBe(false)
    expect(result.current.username).toBeNull()
  })

  it('recupera la sesión guardada al recargar la página', () => {
    localStorage.setItem('dist_token', 'tok')
    localStorage.setItem('dist_user', 'admin')

    const { result } = renderHook(() => useAuth(), { wrapper: conProvider })

    expect(result.current.estaAutenticado).toBe(true)
    expect(result.current.username).toBe('admin')
  })

  it('guardarSesion persiste el token y cerrarSesion lo borra', () => {
    const { result } = renderHook(() => useAuth(), { wrapper: conProvider })

    act(() => result.current.guardarSesion('tok', 'admin'))
    expect(result.current.estaAutenticado).toBe(true)
    expect(localStorage.getItem('dist_token')).toBe('tok')

    act(() => result.current.cerrarSesion())
    expect(result.current.estaAutenticado).toBe(false)
    expect(localStorage.getItem('dist_token')).toBeNull()
    expect(localStorage.getItem('dist_user')).toBeNull()
  })
})
