import { useEffect, useState } from 'react'
import { reporteCajaPorFecha } from '../api/reportesApi'
import { ventasPorFecha } from '../api/ventasApi'
import { obtenerEstadoJornadas } from '../api/jornadasApi'
import Card from '../components/ui/Card'
import Alert from '../components/ui/Alert'
import Badge from '../components/ui/Badge'
import Spinner from '../components/ui/Spinner'
import Button from '../components/ui/Button'
import GastosDelDia from '../components/GastosDelDia'
import { fmt } from '../utils/fmt'

function CajaRow({ icon, label, value, highlight = false }) {
  return (
    <div
      className={`flex items-center justify-between py-3 ${highlight ? 'border-t-2 border-slate-200 mt-2 pt-4' : 'border-b border-slate-100'}`}
    >
      <div className="flex items-center gap-2 text-slate-600">
        <span className="text-lg">{icon}</span>
        <span className={`text-sm ${highlight ? 'font-semibold text-slate-800' : ''}`}>
          {label}
        </span>
      </div>
      <span className={`font-bold ${highlight ? 'text-xl text-amber-700' : 'text-slate-800'}`}>
        {fmt(value)}
      </span>
    </div>
  )
}

const tipoPagoColor = { EFECTIVO: 'emerald', TRANSFERENCIA: 'blue', FIADO: 'rose', ABONO: 'purple' }
const tipoColor = {
  EXTRA: 'amber',
  AA: 'yellow',
  A: 'blue',
  B: 'slate',
  EXTRA_MEDIA: 'orange',
  AA_MEDIA: 'lime',
}
const tipoLabel = {
  EXTRA: 'EXTRA',
  AA: 'AA',
  A: 'A',
  B: 'B',
  EXTRA_MEDIA: '½ EXTRA',
  AA_MEDIA: '½ AA',
}

// Formato YYYY-MM-DD para el input type="date"
const toInputDate = (d) => d.toISOString().slice(0, 10)
const today = toInputDate(new Date())

const fmtFechaJornada = (fecha) =>
  new Date(fecha + 'T12:00:00').toLocaleDateString('es-CO', {
    weekday: 'long',
    day: 'numeric',
    month: 'long',
  })

export default function Reportes() {
  const [caja, setCaja] = useState(null)
  const [ventas, setVentas] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [fecha, setFecha] = useState(today) // fecha seleccionada (YYYY-MM-DD)
  const [buscando, setBuscando] = useState(false)
  const [maxFecha, setMaxFecha] = useState(today) // hasta la fecha de la jornada activa

  // Jornadas (para el switch de hojas)
  const [jornada, setJornada] = useState(null) // ABIERTA
  const [jornadaEnCierre, setJornadaEnCierre] = useState(null) // EN_CIERRE

  const cargar = async (f) => {
    setError('')
    try {
      const [c, v] = await Promise.all([reporteCajaPorFecha(f), ventasPorFecha(f)])
      setCaja(c)
      setVentas(v)
    } catch (e) {
      setError(e.message)
    }
  }

  // Carga inicial desde la jornada activa
  useEffect(() => {
    const init = async () => {
      try {
        const estado = await obtenerEstadoJornadas()
        const fechaActiva = estado?.abierta?.fecha ?? today
        setJornada(estado?.abierta ?? null)
        setJornadaEnCierre(estado?.enCierre ?? null)
        setMaxFecha(fechaActiva)
        setFecha(fechaActiva)
        await cargar(fechaActiva)
      } catch (e) {
        setError(e.message)
        await cargar(today)
      } finally {
        setLoading(false)
      }
    }
    init()
  }, [])

  // Solo las jornadas abierta y en cierre admiten gastos nuevos; las demás están cerradas
  const jornadaIdDe = (f) =>
    jornada?.fecha === f ? jornada.id : jornadaEnCierre?.fecha === f ? jornadaEnCierre.id : null

  const handleBuscar = async (e) => {
    e.preventDefault()
    setBuscando(true)
    await cargar(fecha)
    setBuscando(false)
  }

  const handleHoy = async () => {
    setFecha(maxFecha)
    setBuscando(true)
    await cargar(maxFecha)
    setBuscando(false)
  }

  const handleSwitchHoja = async (f) => {
    setFecha(f)
    setBuscando(true)
    await cargar(f)
    setBuscando(false)
  }

  // Stats
  // Media canasta = 0.5 canastas equivalentes para totales
  const canastasEquiv = (v) =>
    v.tipoProducto === 'EXTRA_MEDIA' || v.tipoProducto === 'AA_MEDIA'
      ? v.cantidad * 0.5
      : v.cantidad

  const totalCanastas = ventas.reduce((a, v) => a + canastasEquiv(v), 0)
  const fmtCanastas = (n) => (Number.isInteger(n) ? String(n) : n.toFixed(1))

  // Ganancia por tipo: null si ninguna venta de ese tipo tiene costo configurado
  const gananciaArr = (arr) => {
    const c = arr.filter((v) => !v.anulada && v.ganancia != null)
    return c.length > 0 ? c.reduce((a, v) => a + Number(v.ganancia), 0) : null
  }

  // Tipos de producto en orden canónico — solo se muestran los que tienen ventas
  const TIPOS_REPORTE = [
    { key: 'EXTRA', label: 'EXTRA', unidad: 'Can.', bg: 'bg-amber-50', text: 'text-amber-700' },
    {
      key: 'EXTRA_MEDIA',
      label: '½ EXTRA',
      unidad: 'Medias',
      bg: 'bg-orange-50',
      text: 'text-orange-700',
    },
    { key: 'AA', label: 'AA', unidad: 'Can.', bg: 'bg-yellow-50', text: 'text-yellow-700' },
    { key: 'AA_MEDIA', label: '½ AA', unidad: 'Medias', bg: 'bg-lime-50', text: 'text-lime-600' },
    { key: 'A', label: 'A', unidad: 'Can.', bg: 'bg-blue-50', text: 'text-blue-600' },
    { key: 'B', label: 'B', unidad: 'Can.', bg: 'bg-slate-100', text: 'text-slate-600' },
  ]

  const fechaLabel = new Date(fecha + 'T12:00:00').toLocaleDateString('es-PE', {
    weekday: 'long',
    year: 'numeric',
    month: 'long',
    day: 'numeric',
  })

  return (
    <div>
      <div className="mb-4">
        <h1 className="text-2xl font-bold text-slate-800">Reportes</h1>
        <p className="text-slate-500 text-sm mt-1 capitalize">{fechaLabel}</p>
      </div>

      {/* Switch rápido de hojas — solo cuando hay dos jornadas activas */}
      {jornadaEnCierre && jornada && (
        <div className="flex items-center gap-2 mb-3 flex-wrap">
          <button
            onClick={() => handleSwitchHoja(jornada.fecha)}
            className={`px-3 py-1.5 rounded-lg text-sm font-medium transition-colors border ${
              fecha === jornada.fecha
                ? 'bg-emerald-50 border-emerald-300 text-emerald-700'
                : 'border-slate-200 text-slate-500 hover:bg-slate-50'
            }`}
          >
            📋 Hoja actual
            <span className="ml-1.5 text-xs opacity-70 capitalize">
              {fmtFechaJornada(jornada.fecha)}
            </span>
          </button>
          <button
            onClick={() => handleSwitchHoja(jornadaEnCierre.fecha)}
            className={`px-3 py-1.5 rounded-lg text-sm font-medium transition-colors border ${
              fecha === jornadaEnCierre.fecha
                ? 'bg-amber-50 border-amber-300 text-amber-700'
                : 'border-slate-200 text-slate-500 hover:bg-slate-50'
            }`}
          >
            📋 Hoja anterior
            <span className="ml-1.5 text-xs opacity-70 capitalize">
              {fmtFechaJornada(jornadaEnCierre.fecha)}
            </span>
          </button>
        </div>
      )}

      {/* Selector de fecha */}
      <form
        onSubmit={handleBuscar}
        className="flex flex-wrap items-center gap-3 mb-6 bg-white border border-slate-200 rounded-xl px-4 py-3 shadow-sm"
      >
        <label
          htmlFor="repo-fecha"
          className="text-slate-500 text-sm font-medium whitespace-nowrap"
        >
          <span aria-hidden="true">📅</span> Ver fecha:
        </label>
        <input
          id="repo-fecha"
          type="date"
          max={maxFecha}
          value={fecha}
          onChange={(e) => setFecha(e.target.value)}
          className="input flex-1 min-w-0 max-w-xs"
        />
        <Button type="submit" loading={buscando} className="whitespace-nowrap">
          Buscar
        </Button>
        {fecha !== maxFecha && (
          <Button
            type="button"
            variant="secondary"
            onClick={handleHoy}
            className="whitespace-nowrap"
          >
            Hoy
          </Button>
        )}
      </form>

      <Alert type="error" message={error} onClose={() => setError('')} />

      {loading ? (
        <Spinner />
      ) : (
        <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
          {/* Caja */}
          <div>
            <h2 className="text-sm font-semibold text-slate-500 uppercase tracking-wider mb-3">
              💰 Cierre de caja
            </h2>
            <Card>
              <CajaRow icon="💵" label="Efectivo" value={caja?.totalEfectivo} />
              <CajaRow icon="📲" label="Transferencia" value={caja?.totalTransferencia} />
              <CajaRow icon="💳" label="Abonos recibidos" value={caja?.totalAbonos} />
              <CajaRow icon="📋" label="Fiado (pendiente)" value={caja?.totalFiado} />
              <CajaRow icon="🏦" label="Total cobrado" value={caja?.totalCobrado} highlight />
              {caja?.totalGanancia != null && Number(caja.totalGanancia) > 0 && (
                <CajaRow icon="📈" label="Ganancia neta" value={caja.totalGanancia} />
              )}
              {Number(caja?.totalGastos) > 0 && (
                <>
                  <CajaRow icon="🧾" label="Menos gastos del día" value={caja.totalGastos} />
                  <CajaRow icon="💵" label="Efectivo neto" value={caja.efectivoNeto} />
                </>
              )}
            </Card>
            <div className="mt-6">
              <GastosDelDia
                fecha={fecha}
                jornadaId={jornadaIdDe(fecha)}
                onCambio={() => reporteCajaPorFecha(fecha).then(setCaja)}
              />
            </div>
          </div>

          {/* Resumen ventas */}
          <div>
            <h2 className="text-sm font-semibold text-slate-500 uppercase tracking-wider mb-3">
              📦 Resumen de ventas
            </h2>
            <Card>
              {ventas.length === 0 ? (
                <p className="text-slate-500 text-sm text-center py-6">
                  No hay ventas registradas este día
                </p>
              ) : (
                <>
                  <div className="grid grid-cols-3 gap-3 mb-4">
                    <div className="text-center bg-slate-50 rounded-lg p-3">
                      <p className="text-2xl font-bold text-slate-700">{ventas.length}</p>
                      <p className="text-xs text-slate-500 mt-1">Ventas</p>
                    </div>
                    <div className="text-center bg-slate-50 rounded-lg p-3">
                      <p className="text-2xl font-bold text-slate-700">
                        {fmtCanastas(totalCanastas)}
                      </p>
                      <p className="text-xs text-slate-500 mt-1">Total canastas</p>
                    </div>
                    <div className="text-center bg-slate-50 rounded-lg p-3">
                      <p className="text-xl font-bold text-amber-700">
                        {fmt(ventas.reduce((a, v) => a + Number(v.total || 0), 0))}
                      </p>
                      <p className="text-xs text-slate-500 mt-1">Total $</p>
                    </div>
                  </div>
                  <div className="grid grid-cols-4 gap-2 mb-4">
                    {TIPOS_REPORTE.map(({ key, label, unidad, bg, text }) => {
                      const data = ventas.filter((v) => v.tipoProducto === key && !v.anulada)
                      if (data.length === 0) return null
                      const total = data.reduce((a, v) => a + v.cantidad, 0)
                      const gan = gananciaArr(data)
                      return (
                        <div key={key} className={`text-center ${bg} rounded-lg p-2`}>
                          <p className={`text-xl font-bold ${text}`}>{total}</p>
                          <p className="text-xs text-slate-500 mt-1">
                            {unidad} {label}
                          </p>
                          {gan != null && (
                            <>
                              <div className="border-t border-white/60 my-1.5" />
                              <p className="text-xs font-semibold text-emerald-700">{fmt(gan)}</p>
                              <p className="text-xs text-slate-500">ganancia</p>
                            </>
                          )}
                        </div>
                      )
                    })}
                  </div>
                  {/* Desglose por tipo de pago */}
                  <div className="space-y-2">
                    {['EFECTIVO', 'TRANSFERENCIA', 'FIADO', 'ABONO'].map((tipo) => {
                      const filtradas = ventas.filter((v) => v.tipoPago === tipo)
                      if (filtradas.length === 0) return null
                      return (
                        <div key={tipo} className="flex items-center justify-between text-sm">
                          <div className="flex items-center gap-2">
                            <Badge color={tipoPagoColor[tipo]}>{tipo}</Badge>
                            <span className="text-slate-500">
                              {filtradas.length} venta{filtradas.length !== 1 ? 's' : ''}
                            </span>
                          </div>
                          <span className="font-medium text-slate-700">
                            {fmt(filtradas.reduce((a, v) => a + Number(v.total || 0), 0))}
                          </span>
                        </div>
                      )
                    })}
                  </div>
                </>
              )}
            </Card>
          </div>

          {/* Detalle ventas */}
          <div className="lg:col-span-2">
            <h2 className="text-sm font-semibold text-slate-500 uppercase tracking-wider mb-3">
              📋 Detalle de ventas ({ventas.length})
            </h2>
            <Card className="p-0 overflow-x-auto">
              <table className="w-full text-sm">
                <thead>
                  <tr className="table-head">
                    <th className="px-4 py-3 text-left">#</th>
                    <th className="px-4 py-3 text-left">Cliente</th>
                    <th className="px-4 py-3 text-left">Tipo</th>
                    <th className="px-4 py-3 text-right">Cant.</th>
                    <th className="px-4 py-3 text-right">P/U</th>
                    <th className="px-4 py-3 text-right">Total</th>
                    <th className="px-4 py-3 text-right">Ganancia</th>
                    <th className="px-4 py-3 text-left">Pago</th>
                    <th className="px-4 py-3 text-left">Hora</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {ventas.length === 0 ? (
                    <tr>
                      <td colSpan={9} className="text-center text-slate-500 py-8">
                        No hay ventas registradas este día
                      </td>
                    </tr>
                  ) : (
                    ventas.map((v, i) => (
                      <tr key={v.id} className="hover:bg-slate-50">
                        <td className="table-cell text-slate-500">{i + 1}</td>
                        <td className="table-cell font-medium">{v.nombreCliente}</td>
                        <td className="table-cell">
                          <Badge color={tipoColor[v.tipoProducto]}>
                            {tipoLabel[v.tipoProducto] ?? v.tipoProducto}
                          </Badge>
                        </td>
                        <td className="table-cell text-right">{v.cantidad}</td>
                        <td className="table-cell text-right">{fmt(v.precioUnitario)}</td>
                        <td className="table-cell text-right font-semibold">{fmt(v.total)}</td>
                        <td className="table-cell text-right text-emerald-700 text-xs">
                          {v.ganancia != null ? (
                            fmt(v.ganancia)
                          ) : (
                            <span className="text-slate-500">—</span>
                          )}
                        </td>
                        <td className="table-cell">
                          <Badge color={tipoPagoColor[v.tipoPago]}>{v.tipoPago}</Badge>
                        </td>
                        <td className="table-cell text-slate-500 text-xs">
                          {v.fecha
                            ? new Date(v.fecha).toLocaleTimeString('es-PE', {
                                hour: '2-digit',
                                minute: '2-digit',
                              })
                            : '-'}
                        </td>
                      </tr>
                    ))
                  )}
                </tbody>
                {ventas.length > 0 && (
                  <tfoot>
                    <tr className="bg-slate-50 font-semibold">
                      <td colSpan={3} className="px-4 py-3 text-slate-600 text-sm">
                        Total ({fmtCanastas(totalCanastas)} canastas equiv.)
                      </td>
                      <td className="px-4 py-3 text-right text-sm">{fmtCanastas(totalCanastas)}</td>
                      <td></td>
                      <td className="px-4 py-3 text-right text-amber-700">
                        {fmt(ventas.reduce((a, v) => a + Number(v.total || 0), 0))}
                      </td>
                      <td className="px-4 py-3 text-right text-emerald-700 text-xs">
                        {ventas.some((v) => v.ganancia != null) ? (
                          fmt(
                            ventas
                              .filter((v) => v.ganancia != null)
                              .reduce((a, v) => a + Number(v.ganancia), 0),
                          )
                        ) : (
                          <span className="text-slate-500">—</span>
                        )}
                      </td>
                      <td colSpan={2}></td>
                    </tr>
                  </tfoot>
                )}
              </table>
            </Card>
          </div>
        </div>
      )}
    </div>
  )
}
