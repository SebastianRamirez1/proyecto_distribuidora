import { useEffect, useState } from 'react'
import { fechasHojaLiquidacion, obtenerHojaLiquidacion } from '../api/hojaLiquidacionApi'
import { obtenerEstadoJornadas } from '../api/jornadasApi'
import BancoDia from '../components/BancoDia'
import CarroRuta from '../components/CarroRuta'
import CierreRuta from '../components/CierreRuta'
import HojaLiquidacion from '../components/HojaLiquidacion'
import HuevoDanado from '../components/HuevoDanado'
import LiquidacionInventario from '../components/LiquidacionInventario'
import MonedasDelDia from '../components/MonedasDelDia'
import { Paso, ResumenPasos } from '../components/PasosLiquidacion'
import RetirosDelDia from '../components/RetirosDelDia'
import Alert from '../components/ui/Alert'
import Button from '../components/ui/Button'
import Spinner from '../components/ui/Spinner'
import { armarPasos, pasoActual } from '../utils/pasosLiquidacion'

const fmtFecha = (fecha) =>
  new Date(fecha + 'T12:00:00').toLocaleDateString('es-CO', {
    weekday: 'long',
    day: 'numeric',
    month: 'long',
  })

/**
 * Liquidación del día, paso a paso: del carro de la ruta a la hoja con su total. También deja ver
 * la liquidación de días anteriores (solo consulta).
 */
export default function Liquidacion() {
  const [jornadas, setJornadas] = useState(null)
  const [fecha, setFecha] = useState(null)
  const [error, setError] = useState('')
  // Sube cada vez que se guarda un bloque, para que la hoja recargue sus totales
  const [version, setVersion] = useState(0)
  const bloqueGuardado = () => setVersion((v) => v + 1)
  // Estado de la hoja: de aquí sale qué pasos están listos
  const [hoja, setHoja] = useState(null)
  // Días con hoja guardada, para ver liquidaciones anteriores
  const [guardadas, setGuardadas] = useState([])

  useEffect(() => {
    Promise.all([obtenerEstadoJornadas(), fechasHojaLiquidacion().catch(() => [])])
      .then(([j, f]) => {
        setJornadas(j)
        setGuardadas(f)
        // Sin jornada abierta, se muestra la última liquidación
        setFecha(j?.abierta?.fecha ?? j?.enCierre?.fecha ?? f[0] ?? null)
      })
      .catch((e) => setError(e.message))
  }, [])

  // Al guardar una hoja, la lista de días guardados se actualiza
  useEffect(() => {
    if (version === 0) return
    fechasHojaLiquidacion()
      .then(setGuardadas)
      .catch(() => {})
  }, [version])

  useEffect(() => {
    if (!fecha) return undefined
    let vigente = true
    obtenerHojaLiquidacion(fecha)
      .then((h) => vigente && setHoja(h))
      .catch(() => vigente && setHoja(null))
    return () => {
      vigente = false
    }
  }, [fecha, version])

  const hojas = [jornadas?.abierta, jornadas?.enCierre].filter(Boolean)
  const editables = hojas.map((h) => h.fecha)
  const anteriores = guardadas.filter((f) => !editables.includes(f))
  const soloConsulta = fecha != null && !editables.includes(fecha)
  const pasos = armarPasos(hoja?.fecha === fecha ? hoja : null)
  const actual = pasoActual(pasos)
  const bloques = {
    1: <CarroRuta fecha={fecha} onCambio={bloqueGuardado} />,
    2: (
      <div className="space-y-6">
        <LiquidacionInventario fecha={fecha} onGuardado={bloqueGuardado} version={version} />
        <HuevoDanado fecha={fecha} onCambio={bloqueGuardado} editable={!soloConsulta} />
      </div>
    ),
    3: <CierreRuta fecha={fecha} onGuardado={bloqueGuardado} />,
    4: (
      <div className="space-y-6">
        <RetirosDelDia fecha={fecha} onCambio={bloqueGuardado} editable={!soloConsulta} />
        <MonedasDelDia fecha={fecha} onCambio={bloqueGuardado} editable={!soloConsulta} />
      </div>
    ),
    5: <BancoDia fecha={fecha} onGuardado={bloqueGuardado} version={version} />,
    6: <HojaLiquidacion fecha={fecha} version={version} onGuardado={bloqueGuardado} />,
  }

  return (
    <div>
      <div className="mb-4">
        <h1 className="text-2xl font-bold text-slate-800">Liquidación</h1>
        {fecha && <p className="text-slate-500 text-sm mt-1 capitalize">{fmtFecha(fecha)}</p>}
      </div>
      <Alert type="error" message={error} onClose={() => setError('')} />
      {anteriores.length > 0 && (
        <div className="mb-4 max-w-xs">
          <label htmlFor="liquidacion-dia" className="label">
            Ver un día anterior
          </label>
          <select
            id="liquidacion-dia"
            className="input"
            value={soloConsulta ? fecha : ''}
            onChange={(e) => e.target.value && setFecha(e.target.value)}
          >
            <option value="">Elige un día…</option>
            {anteriores.map((f) => (
              <option key={f} value={f}>
                {fmtFecha(f)}
              </option>
            ))}
          </select>
        </div>
      )}
      {soloConsulta && (
        <div className="flex flex-wrap items-center gap-3 mb-4">
          <Alert
            type="info"
            message="Estás viendo un día ya cerrado: es solo para consultar, no se puede cambiar."
          />
          {editables.length > 0 && (
            <Button variant="secondary" onClick={() => setFecha(editables[0])}>
              Volver a la hoja actual
            </Button>
          )}
        </div>
      )}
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
          <ResumenPasos pasos={pasos} />
          {pasos.map((p) => (
            <Paso key={p.numero} paso={p} actual={p.numero === actual}>
              {bloques[p.numero]}
            </Paso>
          ))}
        </div>
      ) : (
        !error && <Spinner />
      )}
    </div>
  )
}
