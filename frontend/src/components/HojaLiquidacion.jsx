import { useEffect, useState } from 'react'
import { guardarHojaLiquidacion, obtenerHojaLiquidacion } from '../api/hojaLiquidacionApi'
import { fmt, fmtMiles, parsePrecio } from '../utils/fmt'
import Alert from './ui/Alert'
import Button from './ui/Button'
import Card from './ui/Card'
import Spinner from './ui/Spinner'

const CONCEPTOS = {
  FIADOS_BODEGA: 'Fiados bodega',
  FIADOS_RUTA: 'Fiados ruta',
  INVENTARIO: 'Inventario a precio de liquidación',
  MENUDA_CONTADA: 'C · Menuda contada',
  REGUERO: 'R · Regueros',
  MAYORISTAS: 'Mayoristas',
  PROVEEDORES: 'Deudas a proveedores (resta)',
  BANCO: 'Banco',
}

const PENDIENTES = {
  INVENTARIO: 'la liquidación del inventario',
  FIADOS_RUTA: 'el cierre de la ruta',
  BANCO: 'el banco del día',
}

const CAMPO = { MENUDA_CONTADA: 'menudaContada', REGUERO: 'reguero' }

const fmtFechaCorta = (fecha) =>
  new Date(fecha + 'T12:00:00').toLocaleDateString('es-CO', { day: 'numeric', month: 'long' })

/** Menuda guardada para los inputs; sin guardar, vacía (se cuenta cada día). */
const aFormulario = (d) => {
  const monto = (c) => d.lineas.find((l) => l.concepto === c)?.monto
  return d.guardada
    ? { menudaContada: fmtMiles(monto('MENUDA_CONTADA')), reguero: fmtMiles(monto('REGUERO')) }
    : { menudaContada: '', reguero: '' }
}

/**
 * Hoja de liquidación del día: fiados + inventario + menuda + mayoristas − proveedores + banco. El total se
 * compara con la hoja anterior; si la diferencia es grande, algo quedó mal registrado o contado.
 *
 * `version` cambia cuando otro bloque de la página se guarda, para recargar los totales.
 */
export default function HojaLiquidacion({ fecha, version = 0, onGuardado }) {
  const [datos, setDatos] = useState(null)
  const [form, setForm] = useState(null)
  const [error, setError] = useState('')
  const [exito, setExito] = useState('')
  const [guardando, setGuardando] = useState(false)

  useEffect(() => {
    let vigente = true
    obtenerHojaLiquidacion(fecha)
      .then((d) => {
        if (!vigente) return
        setDatos(d)
        // Al recargar por otro bloque, conserva lo que ya se escribió
        setForm((f) => f ?? aFormulario(d))
      })
      .catch((e) => vigente && setError(e.message))
    return () => {
      vigente = false
    }
  }, [fecha, version])

  if (!datos || !form) return error ? <Alert type="error" message={error} /> : <Spinner />

  const { editable, guardada, pendientes, anterior } = datos
  const valor = (l) => (l.manual ? parsePrecio(form[CAMPO[l.concepto]]) : Number(l.monto))
  const total = datos.lineas.reduce((a, l) => a + valor(l), 0)
  // Lo que el dueño retiró baja el total pero no es descuadre: se suma de vuelta al comparar
  const retiros = Number(datos.retiros ?? 0)
  // Solo se compara con los renglones que también tenía la hoja anterior: uno nuevo en la app no es
  // descuadre el día en que aparece
  const enAnterior = (l) => !anterior?.renglones || anterior.renglones.includes(l.concepto)
  const nuevos = anterior ? datos.lineas.filter((l) => !enAnterior(l)) : []
  const comparable = datos.lineas.filter(enAnterior).reduce((a, l) => a + valor(l), 0)
  const diferencia = anterior ? comparable + retiros - Number(anterior.total) : null
  const descuadre = diferencia != null && Math.abs(diferencia) > Number(datos.umbral)
  const menudaCompleta = form.menudaContada !== '' && form.reguero !== ''

  const guardar = async (e) => {
    e.preventDefault()
    setError('')
    setExito('')
    if (!menudaCompleta) {
      setError('Escribe la menuda contada (C) y los regueros (R), aunque sean cero')
      return
    }
    setGuardando(true)
    try {
      const d = await guardarHojaLiquidacion(fecha, {
        menudaContada: parsePrecio(form.menudaContada),
        reguero: parsePrecio(form.reguero),
      })
      setDatos(d)
      setForm(aFormulario(d))
      setExito('Hoja de liquidación guardada')
      onGuardado?.()
    } catch (err) {
      setError(err.message)
    } finally {
      setGuardando(false)
    }
  }

  return (
    <section aria-labelledby="hoja-titulo" className="mt-6">
      <h2
        id="hoja-titulo"
        className="text-sm font-semibold text-slate-500 uppercase tracking-wider mb-3"
      >
        <span aria-hidden="true">📒</span> Hoja de liquidación
      </h2>
      <Card>
        <Alert type="error" message={error} onClose={() => setError('')} />
        <Alert type="success" message={exito} onClose={() => setExito('')} />
        {editable && pendientes.length > 0 && (
          <Alert
            type="warning"
            message={`Para guardar la hoja, primero guarda ${pendientes
              .map((p) => PENDIENTES[p] ?? p)
              .join(', ')}.`}
          />
        )}
        {datos.desactualizada && (
          <Alert
            type="warning"
            message="Algo cambió después de guardar la hoja (fiados, mayoristas o un bloque del día). Vuelve a guardarla."
          />
        )}
        <p className="text-sm text-slate-600 mb-3">
          {guardada
            ? 'Hoja guardada. Puedes corregirla mientras la jornada siga abierta.'
            : editable
              ? 'Se arma con los bloques de arriba. Solo escribe la menuda contada (C) y los regueros (R).'
              : 'No se guardó la hoja de este día.'}
        </p>
        <form onSubmit={guardar}>
          <table className="w-full text-sm">
            <caption className="sr-only">Bloques de la hoja de liquidación</caption>
            <tbody className="divide-y divide-slate-100">
              {datos.lineas.map((l) => (
                <tr key={l.concepto}>
                  <th scope="row" className="py-2 text-left font-normal text-slate-600">
                    {l.manual ? (
                      <label htmlFor={`hoja-${l.concepto}`}>
                        {CONCEPTOS[l.concepto]}
                        {l.concepto === 'REGUERO' && datos.regueroRuta != null && (
                          <span className="block text-xs text-slate-500">
                            Incluye el de la ruta: {fmt(datos.regueroRuta)}
                          </span>
                        )}
                      </label>
                    ) : (
                      (CONCEPTOS[l.concepto] ?? l.concepto)
                    )}
                  </th>
                  <td className="py-2 text-right">
                    {l.manual ? (
                      <input
                        id={`hoja-${l.concepto}`}
                        inputMode="numeric"
                        disabled={!editable}
                        placeholder="0"
                        value={form[CAMPO[l.concepto]]}
                        onChange={(e) =>
                          setForm((f) => ({ ...f, [CAMPO[l.concepto]]: e.target.value }))
                        }
                        className="input w-40 text-right"
                      />
                    ) : pendientes.includes(l.concepto) ? (
                      <span className="text-slate-400">Pendiente</span>
                    ) : (
                      <span className={Number(l.monto) < 0 ? 'text-red-700' : 'text-slate-800'}>
                        {fmt(l.monto)}
                      </span>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
            <tfoot>
              <tr className="border-t-2 border-slate-200">
                <th scope="row" className="pt-3 text-left text-slate-800">
                  Total
                </th>
                <td className="pt-3 text-right text-xl font-bold text-amber-700">{fmt(total)}</td>
              </tr>
              {anterior && (
                <>
                  <tr>
                    <th scope="row" className="pt-2 text-left font-normal text-slate-600">
                      Hoja anterior ({fmtFechaCorta(anterior.fecha)})
                    </th>
                    <td className="pt-2 text-right text-slate-600">{fmt(anterior.total)}</td>
                  </tr>
                  {nuevos.map((l) => (
                    <tr key={`nuevo-${l.concepto}`}>
                      <th scope="row" className="pt-1 text-left font-normal text-slate-600">
                        {`${CONCEPTOS[l.concepto] ?? l.concepto}: renglón nuevo, la hoja anterior no lo tenía (no cuenta en la diferencia)`}
                      </th>
                      <td className="pt-1 text-right text-slate-600">{fmt(valor(l))}</td>
                    </tr>
                  ))}
                  {retiros > 0 && (
                    <tr>
                      <th scope="row" className="pt-1 text-left font-normal text-slate-600">
                        Retiros del día (no son descuadre)
                      </th>
                      <td className="pt-1 text-right text-slate-600">{fmt(retiros)}</td>
                    </tr>
                  )}
                  <tr>
                    <th scope="row" className="pt-1 text-left font-normal text-slate-600">
                      Diferencia
                    </th>
                    <td
                      className={`pt-1 text-right font-semibold ${
                        descuadre ? 'text-red-700' : 'text-emerald-700'
                      }`}
                    >
                      {`${diferencia > 0 ? '+ ' : ''}${fmt(diferencia)}`}
                    </td>
                  </tr>
                </>
              )}
            </tfoot>
          </table>
          {anterior && menudaCompleta && (
            <p
              role="status"
              className={`text-sm mt-2 ${descuadre ? 'text-red-700' : 'text-emerald-700'}`}
            >
              {descuadre
                ? `No cuadra con la hoja anterior: la diferencia pasa de ${fmt(datos.umbral)}. Revisa conteos, fiados y el banco.`
                : 'Cuadra con la hoja anterior.'}
            </p>
          )}
          {!anterior && (
            <p className="text-sm text-slate-500 mt-2">
              Es la primera hoja: desde mañana se comparará con esta.
            </p>
          )}
          {editable && (
            <div className="flex justify-end mt-4">
              <Button type="submit" loading={guardando} disabled={pendientes.length > 0}>
                {guardada ? 'Volver a guardar' : 'Guardar hoja de liquidación'}
              </Button>
            </div>
          )}
        </form>
      </Card>
    </section>
  )
}
