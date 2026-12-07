import { useEffect, useState } from 'react'
import {
  cambiarEstadoBarrioRuta,
  crearBarrioRuta,
  guardarCierreRuta,
  obtenerBarriosRuta,
  obtenerCierreRuta,
} from '../api/rutaApi'
import { fmt, fmtMiles, parsePrecio } from '../utils/fmt'
import Alert from './ui/Alert'
import Button from './ui/Button'
import Card from './ui/Card'
import Spinner from './ui/Spinner'

const MONTOS = [
  { campo: 'efectivo', label: 'Efectivo neto', ayuda: 'Ya sin gastos ni ganancia' },
  { campo: 'transferencias', label: 'Transferencias', ayuda: 'Pasan al banco' },
  { campo: 'reguero', label: 'Reguero', ayuda: 'Monedas para la devuelta' },
]

/** Convierte la respuesta del servidor en el estado editable del formulario. */
const aFormulario = (d) => ({
  fiados: d.fiados.map((f) => ({
    barrioId: f.barrioId,
    barrio: f.barrio,
    total: Number(f.total) ? fmtMiles(f.total) : '',
  })),
  efectivo: Number(d.efectivo) ? fmtMiles(d.efectivo) : '',
  transferencias: Number(d.transferencias) ? fmtMiles(d.transferencias) : '',
  reguero: Number(d.reguero) ? fmtMiles(d.reguero) : '',
})

/**
 * Bloque de la ruta en la hoja de liquidación. La ruta no usa la app: cada noche se pasan los
 * totales de sus cuadernos (fiados por barrio) y lo que entrega en dinero.
 */
export default function CierreRuta({ fecha, onGuardado }) {
  const [datos, setDatos] = useState(null)
  const [form, setForm] = useState(null)
  const [barrios, setBarrios] = useState([])
  const [nuevoBarrio, setNuevoBarrio] = useState('')
  const [verBarrios, setVerBarrios] = useState(false)
  const [error, setError] = useState('')
  const [exito, setExito] = useState('')
  const [guardando, setGuardando] = useState(false)

  useEffect(() => {
    let vigente = true
    Promise.all([obtenerCierreRuta(fecha), obtenerBarriosRuta()])
      .then(([d, b]) => {
        if (!vigente) return
        setDatos(d)
        setForm(aFormulario(d))
        setBarrios(b)
        // Sin barrios activos no hay cierre posible: se abre la lista para agregarlos
        setVerBarrios(!b.some((x) => x.activo))
      })
      .catch((e) => vigente && setError(e.message))
    return () => {
      vigente = false
    }
  }, [fecha])

  if (!datos || !form) return error ? <Alert type="error" message={error} /> : <Spinner />

  const editable = datos.editable
  const totalFiados = form.fiados.reduce((a, f) => a + parsePrecio(f.total), 0)

  const setFiado = (barrioId, valor) =>
    setForm((f) => ({
      ...f,
      fiados: f.fiados.map((x) => (x.barrioId === barrioId ? { ...x, total: valor } : x)),
    }))

  /** Activa/crea un barrio: aparece en el cierre. Desactivarlo lo saca del cierre. */
  const aplicarBarrio = (b) => {
    setBarrios((lista) => {
      const otros = lista.filter((x) => x.id !== b.id)
      return [...otros, b].sort((x, y) => x.nombre.localeCompare(y.nombre))
    })
    setForm((f) => {
      const sin = f.fiados.filter((x) => x.barrioId !== b.id)
      return {
        ...f,
        fiados: b.activo ? [...sin, { barrioId: b.id, barrio: b.nombre, total: '' }] : sin,
      }
    })
  }

  /** Abre la lista de barrios y lleva el foco al campo para escribir el nombre. */
  const abrirBarrios = () => {
    setVerBarrios(true)
    requestAnimationFrame(() => {
      const campo = document.getElementById('nuevo-barrio')
      campo?.scrollIntoView?.({ block: 'center', behavior: 'smooth' })
      campo?.focus()
    })
  }

  const agregarBarrio = async (e) => {
    e.preventDefault()
    if (!nuevoBarrio.trim()) return
    setError('')
    try {
      aplicarBarrio(await crearBarrioRuta(nuevoBarrio.trim()))
      setNuevoBarrio('')
    } catch (err) {
      setError(err.message)
    }
  }

  const cambiarEstado = async (b) => {
    setError('')
    try {
      aplicarBarrio(await cambiarEstadoBarrioRuta(b.id, !b.activo))
    } catch (err) {
      setError(err.message)
    }
  }

  const guardar = async (e) => {
    e.preventDefault()
    setError('')
    setExito('')
    setGuardando(true)
    try {
      const d = await guardarCierreRuta(fecha, {
        fiados: form.fiados.map((f) => ({ barrioId: f.barrioId, total: parsePrecio(f.total) })),
        efectivo: parsePrecio(form.efectivo),
        transferencias: parsePrecio(form.transferencias),
        reguero: parsePrecio(form.reguero),
      })
      setDatos(d)
      setForm(aFormulario(d))
      setExito('Cierre de la ruta guardado')
      onGuardado?.()
    } catch (err) {
      setError(err.message)
    } finally {
      setGuardando(false)
    }
  }

  return (
    <section aria-labelledby="cierre-ruta-titulo" className="mt-6">
      <h2
        id="cierre-ruta-titulo"
        className="text-sm font-semibold text-slate-500 uppercase tracking-wider mb-3"
      >
        <span aria-hidden="true">🛵</span> Ruta
      </h2>
      <Card>
        <Alert type="error" message={error} onClose={() => setError('')} />
        <Alert type="success" message={exito} onClose={() => setExito('')} />
        <p className="text-sm text-slate-600 mb-3">
          {datos.guardado
            ? 'Cierre guardado. Puedes corregirlo mientras la jornada siga abierta.'
            : editable
              ? 'Pasa los totales de los cuadernos de la ruta. Los fiados vienen del último cierre: actualízalos.'
              : 'No se guardó el cierre de la ruta de este día.'}
        </p>
        <form onSubmit={guardar}>
          <div className="grid gap-6 md:grid-cols-2">
            <fieldset>
              <legend className="text-sm font-semibold text-slate-700 mb-2">
                Fiados por barrio (total del cuaderno)
              </legend>
              {form.fiados.length === 0 && (
                <div className="mb-2">
                  <p className="text-sm text-slate-500 mb-2">Aún no hay barrios en la ruta.</p>
                  <Button type="button" variant="secondary" onClick={abrirBarrios}>
                    Agregar barrios
                  </Button>
                </div>
              )}
              {form.fiados.map((f) => (
                <div key={f.barrioId} className="flex items-center justify-between gap-2 mb-2">
                  <label htmlFor={`fiado-${f.barrioId}`} className="text-sm text-slate-700">
                    {f.barrio}
                  </label>
                  <input
                    id={`fiado-${f.barrioId}`}
                    inputMode="numeric"
                    disabled={!editable}
                    placeholder="0"
                    value={f.total}
                    onChange={(e) => setFiado(f.barrioId, e.target.value)}
                    className="input w-40 text-right"
                  />
                </div>
              ))}
              <p className="flex justify-between border-t border-slate-200 pt-2 text-sm">
                <span className="text-slate-600">Total fiados ruta</span>
                <strong className="text-slate-800">{fmt(totalFiados)}</strong>
              </p>
            </fieldset>

            <fieldset>
              <legend className="text-sm font-semibold text-slate-700 mb-2">
                Lo que entrega la ruta
              </legend>
              {MONTOS.map(({ campo, label, ayuda }) => (
                <div key={campo} className="flex items-center justify-between gap-2 mb-2">
                  <label htmlFor={`ruta-${campo}`} className="text-sm text-slate-700">
                    {label}
                    <span className="block text-xs text-slate-500">{ayuda}</span>
                  </label>
                  <input
                    id={`ruta-${campo}`}
                    inputMode="numeric"
                    disabled={!editable}
                    placeholder="0"
                    value={form[campo]}
                    onChange={(e) => setForm((f) => ({ ...f, [campo]: e.target.value }))}
                    className="input w-40 text-right"
                  />
                </div>
              ))}
            </fieldset>
          </div>

          {editable && (
            <div className="flex justify-end border-t-2 border-slate-200 mt-4 pt-3">
              <Button type="submit" loading={guardando}>
                {datos.guardado ? 'Guardar cambios' : 'Guardar cierre de ruta'}
              </Button>
            </div>
          )}
        </form>

        <details
          id="barrios-ruta"
          open={verBarrios}
          onToggle={(e) => setVerBarrios(e.currentTarget.open)}
          className="mt-4 border-t border-slate-200 pt-3"
        >
          <summary className="cursor-pointer text-sm font-medium text-slate-700 min-h-11 flex items-center">
            Barrios de la ruta
          </summary>
          <ul className="mt-2 divide-y divide-slate-100">
            {barrios.map((b) => (
              <li key={b.id} className="flex items-center justify-between gap-2 py-1">
                <span className={b.activo ? 'text-slate-800' : 'text-slate-400 line-through'}>
                  {b.nombre}
                </span>
                <Button
                  type="button"
                  variant="secondary"
                  onClick={() => cambiarEstado(b)}
                  aria-label={`${b.activo ? 'Desactivar' : 'Activar'} barrio ${b.nombre}`}
                >
                  {b.activo ? 'Desactivar' : 'Activar'}
                </Button>
              </li>
            ))}
          </ul>
          <form onSubmit={agregarBarrio} className="flex flex-wrap gap-2 mt-2">
            <label htmlFor="nuevo-barrio" className="sr-only">
              Nombre del nuevo barrio
            </label>
            <input
              id="nuevo-barrio"
              maxLength={100}
              placeholder="Nombre del barrio"
              value={nuevoBarrio}
              onChange={(e) => setNuevoBarrio(e.target.value)}
              className="input flex-1 min-w-40"
            />
            <Button type="submit" variant="secondary">
              + Agregar barrio
            </Button>
          </form>
        </details>
      </Card>
    </section>
  )
}
