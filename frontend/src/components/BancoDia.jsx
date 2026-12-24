import { useEffect, useState } from 'react'
import { guardarBancoDia, obtenerBancoDia } from '../api/bancoApi'
import { fmt, parsePrecio } from '../utils/fmt'
import Alert from './ui/Alert'
import Button from './ui/Button'
import Card from './ui/Card'
import Spinner from './ui/Spinner'

const CONCEPTOS = {
  EFECTIVO_BODEGA: 'Efectivo bodega (sin gastos)',
  GANANCIA_BODEGA: 'Ganancia bodega',
  EFECTIVO_RUTA: 'Efectivo ruta (ya sin ganancia)',
  EFECTIVO_MAYORISTAS: 'Abonos mayoristas en efectivo',
  MONEDAS_A_MENUDA: 'Monedas que pasaron a la menuda',
  BILLETES_POR_MONEDAS: 'Billetes recibidos por monedas',
  TRANSFERENCIAS_BODEGA: 'Transferencias bodega',
  TRANSFERENCIAS_RUTA: 'Transferencias ruta',
  TRANSFERENCIAS_MAYORISTAS: 'Transferencias mayoristas',
  PAGOS_PROVEEDORES: 'Pagos a proveedores desde el banco',
  RETIROS_EFECTIVO: 'Retiros y pagos del efectivo',
  RETIROS_BANCO: 'Retiros y pagos desde el banco',
}

/**
 * Hoja de banco del día: saldo anterior + efectivo sin ganancias + transferencias − pagos a
 * proveedores − retiros. Los montos los calcula el servidor con lo registrado en la jornada.
 * `version` cambia cuando otro bloque guarda algo: se vuelve a consultar.
 */
export default function BancoDia({ fecha, onGuardado, version }) {
  const [datos, setDatos] = useState(null)
  const [saldoInicial, setSaldoInicial] = useState('')
  const [error, setError] = useState('')
  const [exito, setExito] = useState('')
  const [guardando, setGuardando] = useState(false)

  useEffect(() => {
    let vigente = true
    obtenerBancoDia(fecha)
      .then((d) => vigente && setDatos(d))
      .catch((e) => vigente && setError(e.message))
    return () => {
      vigente = false
    }
  }, [fecha, version])

  if (!datos) return error ? <Alert type="error" message={error} /> : <Spinner />

  const { editable, guardado, requiereSaldoInicial } = datos
  // Primera hoja sin guardar: el saldo anterior es el que se escribe a mano
  const pideSaldo = editable && requiereSaldoInicial && !guardado
  const saldoAnterior = pideSaldo ? parsePrecio(saldoInicial) : Number(datos.saldoAnterior)
  const movimiento = datos.lineas.reduce(
    (a, l) => a + (l.suma ? Number(l.monto) : -Number(l.monto)),
    0,
  )
  const saldoFinal = saldoAnterior + movimiento

  const guardar = async (e) => {
    e.preventDefault()
    setError('')
    setExito('')
    if (pideSaldo && saldoInicial === '') {
      setError('Escribe el saldo inicial del banco (el de la última hoja del cuaderno)')
      return
    }
    setGuardando(true)
    try {
      const d = await guardarBancoDia(
        fecha,
        pideSaldo ? { saldoInicial: parsePrecio(saldoInicial) } : {},
      )
      setDatos(d)
      setExito('Banco del día guardado')
      onGuardado?.()
    } catch (err) {
      setError(err.message)
    } finally {
      setGuardando(false)
    }
  }

  return (
    <section aria-labelledby="banco-titulo" className="mt-6">
      <h2
        id="banco-titulo"
        className="text-sm font-semibold text-slate-500 uppercase tracking-wider mb-3"
      >
        <span aria-hidden="true">🏦</span> Banco
      </h2>
      <Card>
        <Alert type="error" message={error} onClose={() => setError('')} />
        <Alert type="success" message={exito} onClose={() => setExito('')} />
        {datos.desactualizado && (
          <Alert
            type="warning"
            message="Se registraron o anularon movimientos después de guardar. Vuelve a guardar para actualizar el banco."
          />
        )}
        <p className="text-sm text-slate-600 mb-3">
          {guardado
            ? 'Banco guardado. Su saldo final es el saldo anterior del día siguiente.'
            : editable
              ? 'Calculado con lo registrado hoy. Guárdalo al final del día, después del cierre de la ruta. Para abonar a un proveedor, regístralo en Proveedores como pago «Del banco».'
              : 'No se guardó el banco de este día.'}
        </p>
        <form onSubmit={guardar}>
          <table className="w-full text-sm">
            <caption className="sr-only">Movimientos del banco del día</caption>
            <tbody className="divide-y divide-slate-100">
              <tr>
                <th scope="row" className="py-2 text-left font-medium text-slate-700">
                  {pideSaldo ? (
                    <label htmlFor="banco-saldo-inicial">
                      Saldo inicial
                      <span className="block text-xs font-normal text-slate-500">
                        El de la última hoja del cuaderno
                      </span>
                    </label>
                  ) : (
                    'Saldo anterior'
                  )}
                </th>
                <td className="py-2 text-right">
                  {pideSaldo ? (
                    <input
                      id="banco-saldo-inicial"
                      inputMode="numeric"
                      placeholder="0"
                      value={saldoInicial}
                      onChange={(e) => setSaldoInicial(e.target.value)}
                      className="input w-40 text-right"
                    />
                  ) : (
                    <strong>{fmt(saldoAnterior)}</strong>
                  )}
                </td>
              </tr>
              {datos.lineas.map((l) => (
                <tr key={l.concepto}>
                  <th scope="row" className="py-2 text-left font-normal text-slate-600">
                    {CONCEPTOS[l.concepto] ?? l.concepto}
                  </th>
                  <td
                    className={`py-2 text-right ${
                      Number(l.monto) === 0
                        ? 'text-slate-400'
                        : l.suma
                          ? 'text-emerald-700'
                          : 'text-red-700'
                    }`}
                  >
                    {l.suma ? '+ ' : '− '}
                    {fmt(l.monto)}
                  </td>
                </tr>
              ))}
            </tbody>
            <tfoot>
              <tr className="border-t-2 border-slate-200">
                <th scope="row" className="pt-3 text-left text-slate-800">
                  Saldo final
                </th>
                <td
                  className={`pt-3 text-right text-xl font-bold ${
                    saldoFinal < 0 ? 'text-red-700' : 'text-amber-700'
                  }`}
                >
                  {fmt(saldoFinal)}
                </td>
              </tr>
            </tfoot>
          </table>
          {saldoFinal < 0 && !(pideSaldo && saldoInicial === '') && (
            <p className="text-sm text-red-700 mt-2">
              El saldo quedó negativo: revisa los pagos a proveedores marcados desde el banco.
            </p>
          )}
          {editable && (
            <div className="flex justify-end mt-4">
              <Button type="submit" loading={guardando}>
                {guardado ? 'Volver a guardar' : 'Guardar banco del día'}
              </Button>
            </div>
          )}
        </form>
      </Card>
    </section>
  )
}
