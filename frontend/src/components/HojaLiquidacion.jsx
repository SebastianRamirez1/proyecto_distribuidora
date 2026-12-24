import { useEffect, useState } from 'react'
import { guardarHojaLiquidacion, obtenerHojaLiquidacion } from '../api/hojaLiquidacionApi'
import { fmt, fmtMiles, parsePrecio } from '../utils/fmt'
import Alert from './ui/Alert'
import Button from './ui/Button'
import Card from './ui/Card'
import DiagnosticoHoja from './DiagnosticoHoja'
import Spinner from './ui/Spinner'

const CONCEPTOS = {
  FIADOS_BODEGA: 'Fiados bodega',
  FIADOS_RUTA: 'Fiados ruta',
  INVENTARIO: 'Inventario a precio de liquidación',
  MENUDA_CONTADA: 'C · Menuda contada (bolsas del cajón)',
  REGUERO: 'R · Regueros: tarro de $1.000 y $500 y bolsitas de la mesa',
  MENUDA_ESTIMADA: 'R · Tarro de $200, $100 y $50 (estimado)',
  MAYORISTAS: 'Mayoristas',
  BANCO: 'Banco',
}

const PENDIENTES = {
  INVENTARIO: 'la liquidación del inventario',
  FIADOS_RUTA: 'el cierre de la ruta',
  BANCO: 'el banco del día',
}

const CAMPO = {
  MENUDA_CONTADA: 'menudaContada',
  MENUDA_ESTIMADA: 'menudaEstimada',
  REGUERO: 'reguero',
}

// Lo que la app ya sabe que cambia el total (no es descuadre)
const MOTIVOS = {
  RETIROS: 'Retiros del día',
  GASTOS: 'Gastos de la caja',
  GANANCIA_MAYORISTAS: 'Ganancia en ventas a mayoristas',
  CARGOS_PROVEEDORES: 'Huevo que llegó fiado',
  ABONOS_PROVEEDORES: 'Abonos a proveedores desde el banco',
  MERMAS: 'Huevo dañado o repuesto',
}

const conSigno = (n) => `${n > 0 ? '+ ' : n < 0 ? '− ' : ''}${fmt(Math.abs(n))}`

// Hallazgos que se muestran aunque la hoja cuadre: casi siempre son un registro que falta
const SIEMPRE = ['HUEVO_SIN_DEUDA', 'DEUDA_SIN_HUEVO', 'BANCO_NEGATIVO']

// Bloques guardados antes de un movimiento: hay que volver a guardarlos
const BLOQUES = { INVENTARIO: 'el inventario (paso 2)', BANCO: 'el banco (paso 5)' }

const fmtFechaCorta = (fecha) =>
  new Date(fecha + 'T12:00:00').toLocaleDateString('es-CO', { day: 'numeric', month: 'long' })

/** El tarro de monedas pequeñas que propone la app: el de la hoja anterior con las monedas de hoy. */
const sugerida = (d) => (d.menudaEstimadaSugerida != null ? fmtMiles(d.menudaEstimadaSugerida) : '')

/**
 * Menuda guardada para los inputs. Sin guardar, C y R vacíos (se cuentan cada día) y el tarro de
 * monedas pequeñas con lo que propone la app (no se cuenta: se estima).
 */
const aFormulario = (d) => {
  const monto = (c) => d.lineas.find((l) => l.concepto === c)?.monto
  return d.guardada
    ? {
        menudaContada: fmtMiles(monto('MENUDA_CONTADA')),
        menudaEstimada: fmtMiles(monto('MENUDA_ESTIMADA') ?? 0),
        reguero: fmtMiles(monto('REGUERO')),
        sugerida: sugerida(d),
      }
    : {
        menudaContada: '',
        menudaEstimada: sugerida(d),
        reguero: '',
        sugerida: sugerida(d),
      }
}

/**
 * Al recargar por otro bloque se conserva lo escrito. El tarro de monedas pequeñas, si tenía lo que
 * proponía la app, pasa a lo que propone ahora (entraron o salieron monedas de él).
 */
const alRecargar = (form, d) => ({
  ...form,
  menudaEstimada: form.menudaEstimada === form.sugerida ? sugerida(d) : form.menudaEstimada,
  sugerida: sugerida(d),
})

/**
 * Hoja de liquidación del día: fiados + inventario + menuda + mayoristas + banco. El total se
 * compara con la hoja anterior: lo que cambió y no explica nada de lo registrado (retiros, gastos,
 * ganancia de mayoristas) es el descuadre, y el diagnóstico dice dónde buscarlo y qué corregir.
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
        setForm((f) => (f ? alRecargar(f, d) : aFormulario(d)))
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
  const diferencia = anterior ? total - Number(anterior.total) : null
  // Lo que ya explica la app (retiros, gastos, ganancia de mayoristas); el resto es el descuadre
  const explicado = datos.explicado ?? []
  const esperado = explicado.reduce((a, e) => a + Number(e.monto), 0)
  const sinExplicar = diferencia == null ? null : diferencia - esperado
  const descuadre = sinExplicar != null && Math.abs(sinExplicar) > Number(datos.umbral)
  // Con un bloque o la hoja viejos la cuenta aún no sirve para buscar el error: primero se guardan
  const porGuardar = (datos.revisar ?? []).map((c) => BLOQUES[c] ?? c)
  const vieja = datos.desactualizada || porGuardar.length > 0
  const hallazgos = vieja
    ? []
    : (datos.diagnostico ?? []).filter((h) => descuadre || SIEMPRE.includes(h.tipo))
  // Cuánto cambió cada renglón frente a la hoja anterior
  const cambio = (l) => {
    const antes = anterior?.montos?.[l.concepto]
    return antes == null ? null : valor(l) - Number(antes)
  }
  // Monedas anotadas hoy de cada renglón de la menuda: + entraron, − salieron
  const avisoMonedas = (concepto) => {
    const monedas = Number(datos.monedas?.[concepto] ?? 0)
    if (monedas === 0) return null
    if (concepto === 'MENUDA_ESTIMADA' && datos.menudaEstimadaSugerida != null)
      return `Con las monedas de hoy queda en ${fmt(datos.menudaEstimadaSugerida)}.`
    return monedas > 0
      ? `Hoy entraron ${fmt(monedas)} en monedas: cuéntalas aquí.`
      : `Hoy salieron ${fmt(-monedas)} en monedas.`
  }
  const pideEstimada = datos.lineas.some((l) => l.concepto === 'MENUDA_ESTIMADA')
  const menudaCompleta =
    form.menudaContada !== '' &&
    form.reguero !== '' &&
    (!pideEstimada || form.menudaEstimada !== '')

  const guardar = async (e) => {
    e.preventDefault()
    setError('')
    setExito('')
    if (!menudaCompleta) {
      setError(
        'Escribe la menuda contada (C), los regueros (R) y el tarro de monedas pequeñas, aunque sean cero',
      )
      return
    }
    setGuardando(true)
    try {
      const d = await guardarHojaLiquidacion(fecha, {
        menudaContada: parsePrecio(form.menudaContada),
        ...(pideEstimada ? { menudaEstimada: parsePrecio(form.menudaEstimada) } : {}),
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
              ? 'Se arma con los bloques de arriba. Solo escribe la menuda contada del cajón (C) y los regueros (R): el tarro de $1.000 y $500 y las bolsitas de la mesa. El tarro de monedas pequeñas se estima.'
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
                        {l.concepto === 'MENUDA_ESTIMADA' && (
                          <span className="block text-xs text-slate-500">
                            No se cuenta: va el de la hoja anterior. Corrígelo si cambió mucho.
                          </span>
                        )}
                        {l.concepto === 'REGUERO' && datos.regueroRuta != null && (
                          <span className="block text-xs text-slate-500">
                            Incluye el de la ruta: {fmt(datos.regueroRuta)}
                          </span>
                        )}
                        {avisoMonedas(l.concepto) && (
                          <span className="block text-xs text-slate-500">
                            {avisoMonedas(l.concepto)}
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
                    {!pendientes.includes(l.concepto) && cambio(l) != null && cambio(l) !== 0 && (
                      <span className="block text-xs text-slate-500">
                        {conSigno(cambio(l))} vs. hoja anterior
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
                  <tr>
                    <th scope="row" className="pt-1 text-left font-normal text-slate-600">
                      Diferencia
                    </th>
                    <td
                      className={`pt-1 text-right font-semibold ${
                        explicado.length > 0
                          ? 'text-slate-800'
                          : descuadre
                            ? 'text-red-700'
                            : 'text-emerald-700'
                      }`}
                    >
                      {conSigno(diferencia)}
                    </td>
                  </tr>
                  {explicado.map((e) => (
                    <tr key={e.motivo}>
                      <th scope="row" className="pt-1 pl-3 text-left font-normal text-slate-500">
                        {`${MOTIVOS[e.motivo] ?? e.motivo} (explicado)`}
                      </th>
                      <td className="pt-1 text-right text-slate-500">
                        {conSigno(Number(e.monto))}
                      </td>
                    </tr>
                  ))}
                  {explicado.length > 0 && (
                    <tr>
                      <th scope="row" className="pt-1 text-left font-semibold text-slate-700">
                        Sin explicar
                      </th>
                      <td
                        className={`pt-1 text-right font-bold ${
                          descuadre ? 'text-red-700' : 'text-emerald-700'
                        }`}
                      >
                        {conSigno(sinExplicar)}
                      </td>
                    </tr>
                  )}
                </>
              )}
            </tfoot>
          </table>
          {porGuardar.length > 0 && (
            <p role="status" className="text-sm mt-2 text-amber-800">
              Vuelve a guardar {porGuardar.join(' y ')}: se registró algo después de guardarlo y
              esta cuenta cambia. Luego guarda la hoja.
            </p>
          )}
          {anterior && menudaCompleta && !vieja && (
            <div
              role="status"
              className={`text-sm mt-2 ${descuadre ? 'text-red-700' : 'text-emerald-700'}`}
            >
              <p>
                {descuadre
                  ? `No cuadra con la hoja anterior: hay ${fmt(Math.abs(sinExplicar))} ${
                      sinExplicar > 0 ? 'de más' : 'de menos'
                    } que no explica nada de lo registrado.`
                  : 'Cuadra con la hoja anterior: lo que cambió está explicado.'}
              </p>
              {descuadre && hallazgos.length === 0 && (
                <p className="mt-1">
                  La app no encontró un registro que lo explique: revisa los conteos, los fiados y
                  el banco.
                </p>
              )}
            </div>
          )}
          <DiagnosticoHoja hallazgos={hallazgos} guardada={guardada} />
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
