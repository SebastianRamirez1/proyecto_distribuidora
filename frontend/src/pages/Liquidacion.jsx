import { useEffect, useState } from 'react'
import { obtenerEstadoJornadas } from '../api/jornadasApi'
import BancoDia from '../components/BancoDia'
import CierreRuta from '../components/CierreRuta'
import LiquidacionInventario from '../components/LiquidacionInventario'
import Alert from '../components/ui/Alert'
import Spinner from '../components/ui/Spinner'

const fmtFecha = (fecha) =>
  new Date(fecha + 'T12:00:00').toLocaleDateString('es-CO', {
    weekday: 'long',
    day: 'numeric',
    month: 'long',
  })

/** Hoja de liquidación del día. Por ahora: inventario, ruta y banco. */
export default function Liquidacion() {
  const [jornadas, setJornadas] = useState(null)
  const [fecha, setFecha] = useState(null)
  const [error, setError] = useState('')

  useEffect(() => {
    obtenerEstadoJornadas()
      .then((j) => {
        setJornadas(j)
        setFecha(j?.abierta?.fecha)
      })
      .catch((e) => setError(e.message))
  }, [])

  const hojas = [jornadas?.abierta, jornadas?.enCierre].filter(Boolean)

  return (
    <div>
      <div className="mb-4">
        <h1 className="text-2xl font-bold text-slate-800">Liquidación</h1>
        {fecha && <p className="text-slate-500 text-sm mt-1 capitalize">{fmtFecha(fecha)}</p>}
      </div>
      <Alert type="error" message={error} onClose={() => setError('')} />
      {hojas.length > 1 && (
        <div role="group" aria-label="Hoja a liquidar" className="flex flex-wrap gap-2 mb-4">
          {hojas.map((h) => (
            <button
              key={h.fecha}
              type="button"
              aria-pressed={fecha === h.fecha}
              onClick={() => setFecha(h.fecha)}
              className={`px-3 py-1.5 rounded-lg text-sm font-medium border min-h-11 ${
                fecha === h.fecha
                  ? 'bg-amber-50 border-amber-300 text-amber-700'
                  : 'border-slate-200 text-slate-600 hover:bg-slate-50'
              }`}
            >
              {h === jornadas.abierta ? 'Hoja actual' : 'Hoja anterior'} ·{' '}
              <span className="capitalize">{fmtFecha(h.fecha)}</span>
            </button>
          ))}
        </div>
      )}
      {fecha ? (
        <div key={fecha}>
          <LiquidacionInventario fecha={fecha} />
          <CierreRuta fecha={fecha} />
          <BancoDia fecha={fecha} />
        </div>
      ) : (
        !error && <Spinner />
      )}
    </div>
  )
}
