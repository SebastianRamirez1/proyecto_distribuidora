import { useEffect, useState } from 'react'
import { guardarLiquidacionInventario, obtenerLiquidacionInventario } from '../api/liquidacionApi'
import { fmt, fmtMiles, parsePrecio } from '../utils/fmt'
import Alert from './ui/Alert'
import Button from './ui/Button'
import Card from './ui/Card'
import Spinner from './ui/Spinner'

const TIPOS = ['EXTRA', 'AA', 'A', 'B']

const fmtCan = (n) =>
  n == null || n === '' ? '—' : Number.isInteger(Number(n)) ? String(n) : Number(n).toFixed(1)

const aNumero = (v) => (v === '' || v == null ? null : Number(String(v).replace(',', '.')))

/** Canastas con precio especial de un tipo. */
const especialesDe = (excepciones, tipo) =>
  excepciones.filter((e) => e.tipo === tipo).reduce((a, e) => a + (aNumero(e.cantidad) || 0), 0)

/**
 * Convierte la respuesta del servidor en el estado editable del formulario. El servidor guarda el
 * total contado; en el formulario se escribe solo lo de precio normal (total − especiales).
 */
const aFormulario = (d) => ({
  lineas: Object.fromEntries(
    d.lineas.map((l) => [
      l.tipo,
      {
        contado:
          l.contado == null ? '' : Math.max(0, l.contado - especialesDe(d.excepciones, l.tipo)),
        precio: l.precioBase ? fmtMiles(l.precioBase) : '',
      },
    ]),
  ),
  excepciones: d.excepciones.map((e) => ({
    tipo: e.tipo,
    cantidad: String(e.cantidad),
    precio: fmtMiles(e.precio),
  })),
})

/**
 * Bloque de inventario de la hoja de liquidación: arqueo de la bodega (conteo a mano), huevo en
 * otras ubicaciones (según la cuenta de la app) y valor a precio de liquidación, con precios
 * especiales para canastas de otra carga.
 * `version` cambia cuando otro bloque guarda algo (el carro mueve huevo): se vuelve a consultar el
 * stock, conservando lo que ya se escribió.
 */
export default function LiquidacionInventario({ fecha, onGuardado, version = 0 }) {
  const [datos, setDatos] = useState(null)
  const [form, setForm] = useState(null)
  const [error, setError] = useState('')
  const [exito, setExito] = useState('')
  const [guardando, setGuardando] = useState(false)

  useEffect(() => {
    let vigente = true
    obtenerLiquidacionInventario(fecha)
      .then((d) => {
        if (!vigente) return
        setDatos(d)
        setForm((f) => f ?? aFormulario(d))
      })
      .catch((e) => vigente && setError(e.message))
    return () => {
      vigente = false
    }
  }, [fecha, version])

  if (!datos || !form) return error ? <Alert type="error" message={error} /> : <Spinner />

  const editable = datos.editable

  // Cálculo en vivo, igual que el servidor: excepciones a su precio, el resto al precio normal.
  // Lo contado a precio normal más las canastas con precio especial es el total contado.
  const filas = datos.lineas.map((l) => {
    const especiales = form.excepciones.filter((e) => e.tipo === l.tipo)
    const canEspeciales = especialesDe(form.excepciones, l.tipo)
    const normal = aNumero(form.lineas[l.tipo].contado)
    const contado = normal == null ? null : normal + canEspeciales
    const bodega = contado ?? l.sistema
    const canastas = bodega + l.ubicaciones
    const valorEspecial = especiales.reduce(
      (a, e) => a + (aNumero(e.cantidad) || 0) * parsePrecio(e.precio),
      0,
    )
    const precio = parsePrecio(form.lineas[l.tipo].precio)
    return {
      ...l,
      contadoTotal: contado,
      diferencia: contado == null ? null : contado - l.sistema,
      canastas,
      canEspeciales,
      valor: (canastas - canEspeciales) * precio + valorEspecial,
    }
  })
  const total = filas.reduce((a, f) => a + f.valor, 0)
  const excedidos = filas.filter((f) => f.canEspeciales > f.canastas).map((f) => f.tipo)

  const setLinea = (tipo, campo, valor) =>
    setForm((f) => ({
      ...f,
      lineas: { ...f.lineas, [tipo]: { ...f.lineas[tipo], [campo]: valor } },
    }))
  const setExcepcion = (i, campo, valor) =>
    setForm((f) => ({
      ...f,
      excepciones: f.excepciones.map((e, j) => (j === i ? { ...e, [campo]: valor } : e)),
    }))
  const agregarExcepcion = () =>
    setForm((f) => ({
      ...f,
      excepciones: [...f.excepciones, { tipo: 'EXTRA', cantidad: '', precio: '' }],
    }))
  const quitarExcepcion = (i) =>
    setForm((f) => ({ ...f, excepciones: f.excepciones.filter((_, j) => j !== i) }))

  const guardar = async (e) => {
    e.preventDefault()
    setError('')
    setExito('')
    if (excedidos.length) {
      setError(`Hay más canastas con precio especial que canastas en: ${excedidos.join(', ')}`)
      return
    }
    setGuardando(true)
    try {
      const d = await guardarLiquidacionInventario(fecha, {
        lineas: TIPOS.map((tipo) => ({
          tipo,
          contado: filas.find((f) => f.tipo === tipo).contadoTotal,
          precioBase: parsePrecio(form.lineas[tipo].precio),
        })),
        excepciones: form.excepciones
          .filter((x) => x.cantidad !== '' || x.precio !== '')
          .map((x) => ({
            tipo: x.tipo,
            cantidad: aNumero(x.cantidad),
            precio: parsePrecio(x.precio),
          })),
      })
      setDatos(d)
      setForm(aFormulario(d))
      setExito('Inventario liquidado y guardado')
      onGuardado?.()
    } catch (err) {
      setError(err.message)
    } finally {
      setGuardando(false)
    }
  }

  return (
    <section aria-labelledby="liq-inv-titulo">
      <h2
        id="liq-inv-titulo"
        className="text-sm font-semibold text-slate-500 uppercase tracking-wider mb-3"
      >
        <span aria-hidden="true">🥚</span> Inventario
      </h2>
      <Card>
        <Alert type="error" message={error} onClose={() => setError('')} />
        <Alert type="success" message={exito} onClose={() => setExito('')} />
        {datos.desactualizada && (
          <Alert
            type="warning"
            message="Cambió el inventario después de guardar (un traslado, el carro, huevo dañado…). La columna App y Otras ubic. ya muestran lo actual: revisa el conteo y vuelve a guardar."
          />
        )}
        <p className="text-sm text-slate-600 mb-3">
          {datos.guardada
            ? 'Liquidación guardada. Puedes corregirla mientras la jornada siga abierta.'
            : editable
              ? 'Escribe lo que contaste en la bodega y el precio de liquidación de cada tipo. Si no cuentas un tipo, se usa lo que dice la app.'
              : 'No se guardó la liquidación del inventario de este día.'}
        </p>
        <form onSubmit={guardar}>
          <div className="overflow-x-auto">
            <table className="w-full text-sm">
              <caption className="sr-only">Arqueo y valor del inventario por tipo de huevo</caption>
              <thead>
                <tr className="table-head">
                  <th scope="col" className="px-2 py-2 text-left">
                    Tipo
                  </th>
                  <th scope="col" className="px-2 py-2 text-right">
                    App (bodega)
                  </th>
                  <th scope="col" className="px-2 py-2 text-right">
                    Contado a precio normal
                  </th>
                  <th scope="col" className="px-2 py-2 text-right">
                    Diferencia
                  </th>
                  <th scope="col" className="px-2 py-2 text-right">
                    Otras ubic.
                  </th>
                  <th scope="col" className="px-2 py-2 text-right">
                    Canastas
                  </th>
                  <th scope="col" className="px-2 py-2 text-right">
                    Precio
                  </th>
                  <th scope="col" className="px-2 py-2 text-right">
                    Valor
                  </th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {filas.map((f) => (
                  <tr key={f.tipo}>
                    <th scope="row" className="px-2 py-2 text-left font-semibold text-slate-800">
                      {f.tipo}
                    </th>
                    <td className="px-2 py-2 text-right">{fmtCan(f.sistema)}</td>
                    <td className="px-2 py-2 text-right">
                      <input
                        type="number"
                        min="0"
                        step="0.5"
                        disabled={!editable}
                        aria-label={`Canastas ${f.tipo} contadas en la bodega a precio normal`}
                        placeholder={fmtCan(Math.max(0, f.sistema - f.canEspeciales))}
                        value={form.lineas[f.tipo].contado}
                        onChange={(e) => setLinea(f.tipo, 'contado', e.target.value)}
                        className="input w-24 text-right"
                      />
                      {f.canEspeciales > 0 && f.contadoTotal != null && (
                        <span className="block text-xs text-slate-500 mt-1">
                          + {fmtCan(f.canEspeciales)} especiales = {fmtCan(f.contadoTotal)}
                        </span>
                      )}
                    </td>
                    <td
                      className={`px-2 py-2 text-right font-semibold ${
                        f.diferencia == null || f.diferencia === 0
                          ? 'text-slate-500'
                          : f.diferencia < 0
                            ? 'text-red-700'
                            : 'text-amber-700'
                      }`}
                    >
                      {f.diferencia == null
                        ? '—'
                        : f.diferencia === 0
                          ? 'Cuadra'
                          : `${f.diferencia > 0 ? '+' : ''}${fmtCan(f.diferencia)}`}
                    </td>
                    <td className="px-2 py-2 text-right">
                      {f.ubicaciones}
                      {f.enCarro > 0 && (
                        <span className="block text-xs text-slate-500">
                          incl. {f.enCarro} en el carro
                        </span>
                      )}
                    </td>
                    <td className="px-2 py-2 text-right font-semibold">{fmtCan(f.canastas)}</td>
                    <td className="px-2 py-2 text-right">
                      <input
                        inputMode="numeric"
                        disabled={!editable}
                        aria-label={`Precio de liquidación ${f.tipo}`}
                        value={form.lineas[f.tipo].precio}
                        onChange={(e) => setLinea(f.tipo, 'precio', e.target.value)}
                        className="input w-28 text-right"
                      />
                    </td>
                    <td className="px-2 py-2 text-right font-semibold text-slate-800">
                      {fmt(f.valor)}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          <fieldset className="mt-4">
            <legend className="text-sm font-semibold text-slate-700 mb-1">
              Canastas de otro precio (otra carga)
            </legend>
            <p className="text-xs text-slate-500 mb-2">
              Se suman a lo contado a precio normal y se valoran a su precio. Ej.: 200 EXTRA a
              precio normal + 35 a otro precio = 235 contadas.
            </p>
            {form.excepciones.map((x, i) => (
              <div key={i} className="flex flex-wrap items-center gap-2 mb-2">
                <select
                  aria-label={`Tipo del precio especial ${i + 1}`}
                  disabled={!editable}
                  value={x.tipo}
                  onChange={(e) => setExcepcion(i, 'tipo', e.target.value)}
                  className="input w-28"
                >
                  {TIPOS.map((t) => (
                    <option key={t}>{t}</option>
                  ))}
                </select>
                <input
                  type="number"
                  min="0.5"
                  step="0.5"
                  required
                  disabled={!editable}
                  aria-label={`Canastas del precio especial ${i + 1}`}
                  placeholder="Canastas"
                  value={x.cantidad}
                  onChange={(e) => setExcepcion(i, 'cantidad', e.target.value)}
                  className="input w-28 text-right"
                />
                <span className="text-sm text-slate-600">a</span>
                <input
                  inputMode="numeric"
                  required
                  disabled={!editable}
                  aria-label={`Precio especial ${i + 1}`}
                  placeholder="Precio"
                  value={x.precio}
                  onChange={(e) => setExcepcion(i, 'precio', e.target.value)}
                  className="input w-32 text-right"
                />
                {editable && (
                  <button
                    type="button"
                    onClick={() => quitarExcepcion(i)}
                    aria-label={`Quitar precio especial ${i + 1}`}
                    className="min-w-11 min-h-11 rounded-lg text-red-600 hover:bg-red-50"
                  >
                    <span aria-hidden="true">✕</span>
                  </button>
                )}
              </div>
            ))}
            {editable && (
              <Button type="button" variant="secondary" onClick={agregarExcepcion}>
                + Precio especial
              </Button>
            )}
          </fieldset>

          <div className="flex flex-wrap items-center justify-between gap-3 border-t-2 border-slate-200 mt-4 pt-3">
            <p className="text-sm text-slate-700">
              Total inventario: <strong className="text-xl text-amber-700">{fmt(total)}</strong>
            </p>
            {editable && (
              <Button type="submit" loading={guardando}>
                {datos.guardada ? 'Guardar cambios' : 'Guardar liquidación'}
              </Button>
            )}
          </div>
        </form>
      </Card>
    </section>
  )
}
