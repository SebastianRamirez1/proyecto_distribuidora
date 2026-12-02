import { useState } from 'react'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import Modal from './Modal'

function ConBoton() {
  const [abierto, setAbierto] = useState(false)
  return (
    <>
      <button onClick={() => setAbierto(true)}>Abrir</button>
      <Modal isOpen={abierto} onClose={() => setAbierto(false)} title="Nuevo cliente">
        <input aria-label="Nombre" />
        <button>Guardar</button>
      </Modal>
    </>
  )
}

describe('Modal', () => {
  it('se expone como diálogo modal con nombre accesible', () => {
    render(
      <Modal isOpen onClose={() => {}} title="Registrar abono">
        <p>cuerpo</p>
      </Modal>,
    )
    const dialogo = screen.getByRole('dialog', { name: 'Registrar abono' })
    expect(dialogo).toHaveAttribute('aria-modal', 'true')
    expect(screen.getByRole('button', { name: 'Cerrar' })).toBeInTheDocument()
  })

  it('no renderiza nada cerrado', () => {
    render(<Modal isOpen={false} onClose={() => {}} title="x" />)
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
  })

  it('enfoca el primer campo, atrapa el Tab y devuelve el foco al cerrar con Escape', async () => {
    const user = userEvent.setup()
    render(<ConBoton />)
    const abrir = screen.getByRole('button', { name: 'Abrir' })
    await user.click(abrir)

    const nombre = screen.getByLabelText('Nombre')
    expect(nombre).toHaveFocus()

    await user.tab() // Guardar
    expect(screen.getByRole('button', { name: 'Guardar' })).toHaveFocus()
    await user.tab() // vuelve al inicio del diálogo: botón Cerrar
    expect(screen.getByRole('button', { name: 'Cerrar' })).toHaveFocus()
    await user.tab({ shift: true }) // Shift+Tab desde el primero va al último
    expect(screen.getByRole('button', { name: 'Guardar' })).toHaveFocus()

    await user.keyboard('{Escape}')
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
    expect(abrir).toHaveFocus()
  })

  it('el botón Cerrar llama a onClose', async () => {
    const onClose = vi.fn()
    render(<Modal isOpen onClose={onClose} title="x" />)
    await userEvent.click(screen.getByRole('button', { name: 'Cerrar' }))
    expect(onClose).toHaveBeenCalledOnce()
  })
})
