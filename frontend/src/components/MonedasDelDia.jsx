import { useEffect, useState } from 'react'
import { anotarMonedas, eliminarMonedas, monedasPorFecha } from '../api/menudaApi'
import { fmt, parsePrecio } from '../utils/fmt'
import Alert from './ui/Alert'
import Button from './ui/Button'
import Card from './ui/Card'
import Input from './ui/Input'
import Select from './ui/Select'

const TIPOS = {
  ENTRA: {
    opcion: 'Me pagaron con monedas',
    lugar: 'Las guardé en',
    ayuda:
      'La venta o el abono ya sumó esa plata al efectivo del día. Aquí se descuenta del efectivo, porque la vas a contar con la menuda (C o R).',
  },
  SALE: {
    opcion: 'Cambié monedas por billetes',
    lugar: 'Salieron de',
    ayuda:
      'Los billetes que recibiste se suman al efectivo del día. Si los dejaste en la bolsa del contado (C), no lo anotes: ahí se cuentan.',
  },
}

const LUGARES = {
  MENUDA_CONTADA: 'C · Contado (bolsas)',
  REGUERO: 'R · Regueros ($1.000 y $500)',
  MENUDA_ESTIMADA: 'R · Tarro de $200, $100 y $50',
}

const INICIAL = { tipo: 'ENTRA', lugar: 'MENUDA_CONTADA', monto: '', nota: '' }

/**
 * Monedas de la jornada: las de un pago que se guardan en la menuda, o las que se cambian por
 * billetes. Pasan de un lado a otro, así que se descuentan (o se suman) del efectivo en el banco para
 * que la hoja no las cuente dos veces.
 * `onCambio` se llama tras anotar o eliminar, para recargar el banco y la hoja.
 * `editable` en falso (un día ya cerrado): solo se consultan.
 */
export default function MonedasDelDia({ fecha, onCambio, editable = true }) {
  const [movimientos, setMovimientos] = useState([])
  const [form, setForm] = useState(INICIAL)
  const [guardando, setGuardando] = useState(false)
  const [error, setError] = useState('')

  useEffect(() => {
    let vigente = true
    monedasPorFecha(fecha)
      .then((m) => vigente && setMovimientos(m))
      .catch((e) => vigente && setError(e.message))
    return () => {
      vigente = false
    }
  }, [fecha])

  const cambiar = (campo) => (e) => setForm((f) => ({ ...f, [campo]: e.target.value }))

  const recargar = async () => {
    setMovimientos(await monedasPorFecha(fecha))
    onCambio?.()
  }

  const handleSubmit = async (e) => {
    e.preventDefault()
    setError('')
    const monto = parsePrecio(form.monto)
    if (monto <= 0) {
      setError('Escribe cuánto fue en monedas')
      return
    }
    setGuardando(true)
    try {
      const nota = form.nota.trim()
      await anotarMonedas(fecha, {
        tipo: form.tipo,
        lugar: form.lugar,
        monto,
        ...(nota ? { nota } : {}),
      })
      setForm((f) => ({ ...f, monto: '', nota: '' }))
      await recargar()
    } catch (err) {
      setError(err.message)
    } finally {
      setGuardando(false)
    }
  }

  const describir = (m) => `${TIPOS[m.tipo].opcion}: ${fmt(m.monto)}`

  const handleEliminar = async (m) => {
    if (!window.confirm(`¿Eliminar "${describir(m)}"?`)) return
    setError('')
    try {
      await eliminarMonedas(m.id)
      await recargar()
    } catch (err) {
      setError(err.message)
    }
  }

  const efectivo = movimientos.reduce(
    (a, m) => a + (m.tipo === 'SALE' ? Number(m.monto) : -Number(m.monto)),
    0,
  )

  return (
    <section aria-labelledby="monedas-titulo">
      <h3
        id="monedas-titulo"
        className="text-sm font-semibold text-slate-500 uppercase tracking-wider mb-3 scroll-mt-20"
      >
        <span aria-hidden="true">👛</span> Monedas
      </h3>
      <Card>
        <Alert type="error" message={error} onClose={() => setError('')} />
        {editable && (
          <form onSubmit={handleSubmit} className="mb-2">
            <div className="flex flex-wrap items-end gap-2">
              <div className="w-full sm:w-60">
                <Select label="¿Qué pasó?" value={form.tipo} onChange={cambiar('tipo')}>
                  {Object.entries(TIPOS).map(([valor, t]) => (
                    <option key={valor} value={valor}>
                      {t.opcion}
                    </option>
                  ))}
                </Select>
              </div>
              <div className="w-full sm:w-60">
                <Select
                  label={TIPOS[form.tipo].lugar}
                  value={form.lugar}
                  onChange={cambiar('lugar')}
                >
                  {Object.entries(LUGARES).map(([valor, texto]) => (
                    <option key={valor} value={valor}>
                      {texto}
                    </option>
                  ))}
                </Select>
              </div>
              <div className="w-36">
                <Input
                  label="Cuánto"
                  inputMode="numeric"
                  placeholder="50.000"
                  value={form.monto}
                  onChange={cambiar('monto')}
                />
              </div>
              <div className="flex-1 min-w-40">
                <Input
                  label="Nota (opcional)"
                  placeholder="Quién fue"
                  maxLength={100}
                  value={form.nota}
                  onChange={cambiar('nota')}
                />
              </div>
              <Button type="submit" loading={guardando} className="mb-3">
                Anotar monedas
              </Button>
            </div>
            <p className="text-sm text-slate-600">{TIPOS[form.tipo].ayuda}</p>
          </form>
        )}
        {movimientos.length === 0 ? (
          <p className="text-slate-500 text-sm text-center py-3">Sin monedas anotadas este día</p>
        ) : (
          <>
            <ul className="divide-y divide-slate-100">
              {movimientos.map((m) => (
                <li key={m.id} className="flex items-center justify-between gap-2 py-2">
                  <span className="text-sm text-slate-700 min-w-0 break-words">
                    {TIPOS[m.tipo].opcion}
                    {m.nota && ` · ${m.nota}`}
                    <span className="block text-xs text-slate-500">
                      {TIPOS[m.tipo].lugar} {LUGARES[m.lugar]}
                    </span>
                  </span>
                  <span className="flex items-center gap-2 shrink-0">
                    <span className="font-semibold text-slate-800">{fmt(m.monto)}</span>
                    {editable && (
                      <button
                        type="button"
                        onClick={() => handleEliminar(m)}
                        aria-label={`Eliminar: ${describir(m)}`}
                        className="min-w-11 min-h-11 rounded-lg text-red-600 hover:bg-red-50"
                      >
                        <span aria-hidden="true">✕</span>
                      </button>
                    )}
                  </span>
                </li>
              ))}
            </ul>
            <div className="flex items-center justify-between border-t-2 border-slate-200 mt-2 pt-3">
              <span className="text-sm font-semibold text-slate-800">
                Cambio en el efectivo del día
              </span>
              <span className={`font-bold ${efectivo < 0 ? 'text-red-600' : 'text-emerald-700'}`}>
                {efectivo < 0 ? '− ' : efectivo > 0 ? '+ ' : ''}
                {fmt(Math.abs(efectivo))}
              </span>
            </div>
          </>
        )}
      </Card>
    </section>
  )
}
