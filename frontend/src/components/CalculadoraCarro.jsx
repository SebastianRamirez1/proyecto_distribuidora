import { useEffect, useState } from 'react'
import { obtenerPrecioCosto, obtenerPrecioPublico } from '../api/preciosApi'
import { calcularCarro, filasCarro } from '../utils/carroProveedor'
import { fmt } from '../utils/fmt'

/**
 * Calcula lo que cuesta un carro de huevo y la ganancia que dejaría vendido a precio público.
 * Trae el costo y el precio público actuales; se pueden cambiar si el carro llegó a otro precio.
 * `onUsarCosto(monto)` pasa el costo del carro al monto de la deuda.
 */
export default function CalculadoraCarro({ onUsarCosto }) {
  const [filas, setFilas] = useState(() => filasCarro(null, null))
  const [avisoPrecios, setAvisoPrecios] = useState('')

  useEffect(() => {
    let vigente = true
    Promise.all([obtenerPrecioCosto(), obtenerPrecioPublico()])
      .then(([costos, publico]) => vigente && setFilas(filasCarro(costos, publico)))
      .catch(() => vigente && setAvisoPrecios('No se pudieron traer los precios: escríbelos'))
    return () => {
      vigente = false
    }
  }, [])

  const cambiar = (i, campo, valor) =>
    setFilas((fs) => fs.map((f, j) => (j === i ? { ...f, [campo]: valor } : f)))

  const total = calcularCarro(filas)
  const margen = total.venta > 0 ? Math.round((total.ganancia / total.venta) * 100) : 0

  return (
    <fieldset className="border border-slate-200 rounded-lg p-3 mb-3">
      <legend className="text-sm font-semibold text-slate-700 px-1">Calcular el carro</legend>
      <p className="text-xs text-slate-500 mb-2">
        Escribe las canastas que llegaron. El costo y la venta salen de Precios; cámbialos si este
        carro vino a otro precio.
      </p>
      {avisoPrecios && <p className="text-xs text-amber-700 mb-2">{avisoPrecios}</p>}
      <table className="w-full text-sm">
        <thead>
          <tr className="text-xs text-slate-500">
            <th className="text-left font-medium pb-1">Tipo</th>
            <th className="text-left font-medium pb-1">Canastas</th>
            <th className="text-left font-medium pb-1">Costo c/u</th>
            <th className="text-left font-medium pb-1">Venta c/u</th>
          </tr>
        </thead>
        <tbody>
          {filas.map((f, i) => (
            <tr key={f.tipo}>
              <th scope="row" className="text-left font-semibold text-slate-700 pr-2">
                {f.tipo}
              </th>
              {[
                ['canastas', 'Canastas', 'decimal'],
                ['costo', 'Costo por canasta', 'numeric'],
                ['venta', 'Venta por canasta', 'numeric'],
              ].map(([campo, nombre, modo]) => (
                <td key={campo} className="pr-1 pb-1">
                  <input
                    aria-label={`${nombre} ${f.tipo}`}
                    inputMode={modo}
                    className="input py-1.5"
                    placeholder="0"
                    value={f[campo]}
                    onChange={(e) => cambiar(i, campo, e.target.value)}
                  />
                </td>
              ))}
            </tr>
          ))}
        </tbody>
      </table>
      <dl className="mt-2 text-sm space-y-1" aria-live="polite">
        <div className="flex justify-between">
          <dt className="text-slate-600">Costo del carro ({total.canastas} canastas)</dt>
          <dd className="font-semibold text-slate-800">{fmt(total.costo)}</dd>
        </div>
        <div className="flex justify-between">
          <dt className="text-slate-600">Vendido a precio público</dt>
          <dd className="font-semibold text-slate-800">{fmt(total.venta)}</dd>
        </div>
        <div className="flex justify-between">
          <dt className="text-slate-700 font-semibold">Ganancia estimada</dt>
          <dd className={`font-bold ${total.ganancia < 0 ? 'text-red-700' : 'text-emerald-700'}`}>
            {fmt(total.ganancia)}
            {total.venta > 0 && ` (${margen} %)`}
          </dd>
        </div>
      </dl>
      {total.ganancia < 0 && (
        <p className="text-xs text-red-700 mt-1">
          Con estos precios el carro se vendería perdiendo.
        </p>
      )}
      <button
        type="button"
        onClick={() => onUsarCosto(total.costo)}
        disabled={total.costo <= 0}
        className="mt-2 text-sm font-medium text-amber-700 hover:underline disabled:text-slate-400 disabled:no-underline min-h-11"
      >
        Usar {fmt(total.costo)} como monto de la deuda
      </button>
    </fieldset>
  )
}
