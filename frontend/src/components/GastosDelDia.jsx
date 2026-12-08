import { useEffect, useState } from 'react'
import { eliminarGasto, gastosPorFecha, registrarGasto } from '../api/gastosApi'
import { fmt, parsePrecio } from '../utils/fmt'
import { GASTO_GRANDE } from '../utils/avisosPrecio'
import Alert from './ui/Alert'
import Button from './ui/Button'
import Card from './ui/Card'
import Input from './ui/Input'

/**
 * Gastos pagados con el efectivo de la bodega en la jornada de `fecha`.
 * Si `jornadaId` es null la jornada ya está cerrada: solo se muestran.
 * `onCambio` se llama tras registrar o eliminar, para recargar el cierre de caja.
 */
export default function GastosDelDia({ fecha, jornadaId, onCambio }) {
  const editable = jornadaId != null
  const [gastos, setGastos] = useState([])
  const [concepto, setConcepto] = useState('')
  const [monto, setMonto] = useState('')
  const [guardando, setGuardando] = useState(false)
  const [error, setError] = useState('')

  useEffect(() => {
    let vigente = true
    gastosPorFecha(fecha)
      .then((g) => vigente && setGastos(g))
      .catch((e) => vigente && setError(e.message))
    return () => {
      vigente = false
    }
  }, [fecha])

  const recargar = async () => {
    setGastos(await gastosPorFecha(fecha))
    onCambio?.()
  }

  const handleSubmit = async (e) => {
    e.preventDefault()
    setError('')
    const valor = parsePrecio(monto)
    if (!concepto.trim() || valor <= 0) {
      setError('Escribe el concepto y un monto mayor a cero')
      return
    }
    if (valor >= GASTO_GRANDE && !window.confirm(`¿Seguro que el gasto es de ${fmt(valor)}?`))
      return
    setGuardando(true)
    try {
      await registrarGasto({ concepto: concepto.trim(), monto: valor, jornadaId })
      setConcepto('')
      setMonto('')
      await recargar()
    } catch (err) {
      setError(err.message)
    } finally {
      setGuardando(false)
    }
  }

  const handleEliminar = async (g) => {
    if (!window.confirm(`¿Eliminar el gasto "${g.concepto}" de ${fmt(g.monto)}?`)) return
    setError('')
    try {
      await eliminarGasto(g.id)
      await recargar()
    } catch (err) {
      setError(err.message)
    }
  }

  const total = gastos.reduce((a, g) => a + Number(g.monto), 0)

  return (
    <section aria-labelledby="gastos-titulo">
      <h2
        id="gastos-titulo"
        className="text-sm font-semibold text-slate-500 uppercase tracking-wider mb-3"
      >
        <span aria-hidden="true">🧾</span> Gastos del día
      </h2>
      <Card>
        <Alert type="error" message={error} onClose={() => setError('')} />
        {editable && (
          <form onSubmit={handleSubmit} className="flex flex-wrap items-end gap-2 mb-2">
            <div className="flex-1 min-w-40">
              <Input
                label="Concepto"
                placeholder="Bolsas, comida…"
                maxLength={100}
                value={concepto}
                onChange={(e) => setConcepto(e.target.value)}
              />
            </div>
            <div className="w-36">
              <Input
                label="Monto"
                inputMode="numeric"
                placeholder="15.000"
                value={monto}
                onChange={(e) => setMonto(e.target.value)}
              />
            </div>
            <Button type="submit" loading={guardando} className="mb-3">
              Agregar
            </Button>
          </form>
        )}
        {gastos.length === 0 ? (
          <p className="text-slate-500 text-sm text-center py-3">Sin gastos este día</p>
        ) : (
          <ul className="divide-y divide-slate-100">
            {gastos.map((g) => (
              <li key={g.id} className="flex items-center justify-between gap-2 py-2">
                <span className="text-sm text-slate-700 min-w-0 break-words">{g.concepto}</span>
                <span className="flex items-center gap-2 shrink-0">
                  <span className="font-semibold text-slate-800">{fmt(g.monto)}</span>
                  {editable && (
                    <button
                      type="button"
                      onClick={() => handleEliminar(g)}
                      aria-label={`Eliminar gasto ${g.concepto}`}
                      className="min-w-11 min-h-11 rounded-lg text-red-600 hover:bg-red-50"
                    >
                      <span aria-hidden="true">✕</span>
                    </button>
                  )}
                </span>
              </li>
            ))}
          </ul>
        )}
        <div className="flex items-center justify-between border-t-2 border-slate-200 mt-2 pt-3">
          <span className="text-sm font-semibold text-slate-800">Total gastos</span>
          <span className="font-bold text-red-600">{fmt(total)}</span>
        </div>
      </Card>
    </section>
  )
}
