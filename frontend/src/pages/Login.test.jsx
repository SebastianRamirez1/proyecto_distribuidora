import { beforeEach, describe, expect, it, vi } from 'vitest'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { AuthProvider } from '../context/AuthContext'
import Login from './Login'
import { login } from '../api/authApi'

vi.mock('../api/authApi', () => ({ login: vi.fn() }))

const renderLogin = () =>
  render(
    <AuthProvider>
      <MemoryRouter initialEntries={['/login']}>
        <Routes>
          <Route path="/login" element={<Login />} />
          <Route path="/dashboard" element={<h1>Panel principal</h1>} />
        </Routes>
      </MemoryRouter>
    </AuthProvider>,
  )

// TODO(a11y): usar getByLabelText cuando las etiquetas se asocien a los inputs.
const usuario = () => screen.getByPlaceholderText('admin')
const clave = () => screen.getByPlaceholderText('••••••••')
const botonIngresar = () => screen.getByRole('button', { name: /ingresar/i })

describe('Login', () => {
  beforeEach(() => {
    vi.mocked(login).mockReset()
  })

  it('pide completar los campos y no llama al servidor si están vacíos', async () => {
    renderLogin()

    await userEvent.click(botonIngresar())

    expect(screen.getByText('Completa todos los campos')).toBeInTheDocument()
    expect(login).not.toHaveBeenCalled()
  })

  it('con credenciales válidas guarda la sesión y entra al panel', async () => {
    vi.mocked(login).mockResolvedValue({ token: 'tok', username: 'admin' })
    renderLogin()

    await userEvent.type(usuario(), '  admin ')
    await userEvent.type(clave(), 'secreta')
    await userEvent.click(botonIngresar())

    expect(await screen.findByRole('heading', { name: 'Panel principal' })).toBeInTheDocument()
    expect(login).toHaveBeenCalledWith('admin', 'secreta')
    expect(localStorage.getItem('dist_token')).toBe('tok')
  })

  it('con credenciales incorrectas muestra el error y no guarda sesión', async () => {
    vi.mocked(login).mockRejectedValue(new Error('Usuario o contraseña incorrectos'))
    renderLogin()

    await userEvent.type(usuario(), 'admin')
    await userEvent.type(clave(), 'mala')
    await userEvent.click(botonIngresar())

    expect(await screen.findByText(/Usuario o contraseña incorrectos/)).toBeInTheDocument()
    expect(localStorage.getItem('dist_token')).toBeNull()
    expect(botonIngresar()).toBeEnabled()
  })
})
