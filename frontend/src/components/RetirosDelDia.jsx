import { useEffect, useState } from 'react'
import { eliminarRetiro, registrarRetiro, retirosPorFecha } from '../api/retirosApi'
import { fmt, parsePrecio } from '../utils/fmt'
import Alert from './ui/Alert'
import Button from './ui/Button'
import Card from './ui/Card'
import Input from './ui/Input'
import Select from './ui/Select'

const ORIGENES = { EFECTIVO: '💵 Efectivo del día', BANCO: '🏦 Banco' }

/**
 * Dinero que el dueño saca en la jornada, para él o para pagar otras cosas. Resta en la hoja de
 * banco, no cambia la ganancia y la hoja de liquidación no lo cuenta como descuadre.
 * `onCambio` se llama tras registrar o eliminar, para recargar el banco y la hoja.
 * `editable` en falso (un día ya cerrado): solo se consultan.
 */
export default function RetirosDelDia({ fecha, onCambio, editable = true }) {
  const [retiros, setRetiros] = useState([])
  const [origen, setOrigen] = useState('EFECTIVO')
  const [concepto, setConcepto] = useState('')
  const [monto, setMonto] = useState('')
  const [guardando, setGuardando] = useState(false)
  const [error, setError] = useState('')

  useEffect(() => {
    let vigente = true
    retirosPorFecha(fecha)
      .then((r) => vigente && setRetiros(r))
      .catch((e) => vigente && setError(e.message))
    return () => {
      vigente = false
    }
  }, [fecha])

  const recargar = async () => {
    setRetiros(await retirosPorFecha(fecha))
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
    setGuardando(true)
    try {
      await registrarRetiro(fecha, { origen, concepto: concepto.trim(), monto: valor })
      setConcepto('')
      setMonto('')
      await recargar()
    } catch (err) {
      setError(err.message)
    } finally {
      setGuardando(false)
    }
  }

  const handleEliminar = async (r) => {
    if (!window.confirm(`¿Eliminar el retiro "${r.concepto}" de ${fmt(r.monto)}?`)) return
    setError('')
    try {
      await eliminarRetiro(r.id)
      await recargar()
    } catch (err) {
      setError(err.message)
    }
  }

  const total = retiros.reduce((a, r) => a + Number(r.monto), 0)

  return (
    <section aria-labelledby="retiros-titulo" className="mt-6">
      <h2
        id="retiros-titulo"
        className="text-sm font-semibold text-slate-500 uppercase tracking-wider mb-3"
      >
        <span aria-hidden="true">💸</span> Retiros y otros pagos
      </h2>
      <Card>
        <Alert type="error" message={error} onClose={() => setError('')} />
        <p className="text-sm text-slate-600 mb-3">
          Plata que el dueño saca, para él o para pagar otras cosas. Resta en el banco y no cuenta
          como descuadre en la hoja.
        </p>
        {editable && (
          <form onSubmit={handleSubmit} className="flex flex-wrap items-end gap-2 mb-2">
            <div className="w-48">
              <Select label="Sale de" value={origen} onChange={(e) => setOrigen(e.target.value)}>
                {Object.entries(ORIGENES).map(([valor, texto]) => (
                  <option key={valor} value={valor}>
                    {texto}
                  </option>
                ))}
              </Select>
            </div>
            <div className="flex-1 min-w-40">
              <Input
                label="Concepto"
                placeholder="Retiro del dueño, pago arriendo…"
                maxLength={100}
                value={concepto}
                onChange={(e) => setConcepto(e.target.value)}
              />
            </div>
            <div className="w-36">
              <Input
                label="Monto"
                inputMode="numeric"
                placeholder="200.000"
                value={monto}
                onChange={(e) => setMonto(e.target.value)}
              />
            </div>
            <Button type="submit" loading={guardando} className="mb-3">
              Agregar
            </Button>
          </form>
        )}
        {retiros.length === 0 ? (
          <p className="text-slate-500 text-sm text-center py-3">Sin retiros este día</p>
        ) : (
          <ul className="divide-y divide-slate-100">
            {retiros.map((r) => (
              <li key={r.id} className="flex items-center justify-between gap-2 py-2">
                <span className="text-sm text-slate-700 min-w-0 break-words">
                  {r.concepto}
                  <span className="block text-xs text-slate-500">{ORIGENES[r.origen]}</span>
                </span>
                <span className="flex items-center gap-2 shrink-0">
                  <span className="font-semibold text-slate-800">{fmt(r.monto)}</span>
                  {editable && (
                    <button
                      type="button"
                      onClick={() => handleEliminar(r)}
                      aria-label={`Eliminar retiro ${r.concepto}`}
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
          <span className="text-sm font-semibold text-slate-800">Total retiros</span>
          <span className="font-bold text-red-600">{fmt(total)}</span>
        </div>
      </Card>
    </section>
  )
}
