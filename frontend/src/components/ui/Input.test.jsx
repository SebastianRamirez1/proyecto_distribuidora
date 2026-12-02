import { render, screen } from '@testing-library/react'
import { describe, expect, it } from 'vitest'
import Input from './Input'
import Select from './Select'

describe('Input y Select', () => {
  it('asocian la etiqueta al campo', () => {
    render(
      <>
        <Input label="Nombre" />
        <Select label="Tipo">
          <option>A</option>
        </Select>
      </>,
    )
    expect(screen.getByLabelText('Nombre').tagName).toBe('INPUT')
    expect(screen.getByLabelText('Tipo').tagName).toBe('SELECT')
  })

  it('anuncian el error como descripción del campo', () => {
    render(<Input label="Teléfono" error="Solo números" />)
    const campo = screen.getByLabelText('Teléfono')
    expect(campo).toHaveAttribute('aria-invalid', 'true')
    expect(campo).toHaveAccessibleDescription('Solo números')
  })

  it('respeta un id explícito', () => {
    render(<Input label="NIT" id="nit" />)
    expect(screen.getByLabelText('NIT')).toHaveAttribute('id', 'nit')
  })
})
