import { useEffect, useState } from 'react'
import { anularDelCarroRuta, obtenerCarroRuta, registrarEnCarroRuta } from '../api/rutaApi'
import { listarUbicaciones } from '../api/ubicacionesApi'
import Alert from './ui/Alert'
import Button from './ui/Button'
import Card from './ui/Card'
import Input from './ui/Input'
import Select from './ui/Select'
import Spinner from './ui/Spinner'

const TIPOS = ['EXTRA', 'AA', 'A', 'B']
const STOCK = { EXTRA: 'stockExtra', AA: 'stockAA', A: 'stockA', B: 'stockB' }
const BODEGA = 'Bodega principal'
const EN_CARRO = 'CARRO'
const INICIAL = {
  tipo: 'CARGA',
  tipoProducto: 'AA',
  cantidad: '',
  ubicacionId: '',
  paraManana: false,
}

/**
 * Carro de la ruta: el huevo que se carga sale de la bodega principal o de otra ubicación, y el
 * que sobra vuelve a la bodega o a otra ubicación, o se queda en el carro para mañana. Lo que no
 * vuelve se vendió en la ruta. Lo cargado para mañana (la noche anterior) empieza el carro del día
 * siguiente.
 */
export default function CarroRuta({ fecha, onCambio }) {
  const [carro, setCarro] = useState(null)
  const [ubicaciones, setUbicaciones] = useState([])
  const [form, setForm] = useState(INICIAL)
  const [error, setError] = useState('')
  const [enviando, setEnviando] = useState(false)

  useEffect(() => {
    let vigente = true
    Promise.all([obtenerCarroRuta(fecha), listarUbicaciones()])
      .then(([c, u]) => {
        if (!vigente) return
        setCarro(c)
        setUbicaciones(u)
      })
      .catch((e) => vigente && setError(e.message))
    return () => {
      vigente = false
    }
  }, [fecha])

  if (!carro) return error ? <Alert type="error" message={error} /> : <Spinner />

  const nombreDe = (id) =>
    id == null ? BODEGA : (ubicaciones.find((u) => u.id === id)?.nombre ?? 'Ubicación')
  const activas = ubicaciones.filter((u) => u.activa)
  const carga = form.tipo === 'CARGA'
  const conMovimiento = carro.resumen.filter((r) => r.cargado > 0 || r.paraManana > 0)
  const quedaEnCarro = !carga && form.ubicacionId === EN_CARRO

  /** Tras cada cambio se recargan el carro y el stock de las ubicaciones. */
  const aplicar = async (accion) => {
    setError('')
    setEnviando(true)
    try {
      const [c, u] = await Promise.all([accion(), listarUbicaciones()])
      setCarro(c)
      setUbicaciones(u)
      onCambio?.()
      return true
    } catch (err) {
      setError(err.message)
      return false
    } finally {
      setEnviando(false)
    }
  }

  const registrar = async (e) => {
    e.preventDefault()
    const data = {
      tipo: form.tipo,
      tipoProducto: form.tipoProducto,
      cantidad: Number(form.cantidad),
    }
    if (quedaEnCarro) data.paraSiguiente = true
    else if (form.ubicacionId) data.ubicacionId = Number(form.ubicacionId)
    if (carga && form.paraManana) data.paraSiguiente = true
    if (await aplicar(() => registrarEnCarroRuta(fecha, data))) {
      setForm((f) => ({ ...f, cantidad: '' }))
    }
  }

  const anular = (m) => aplicar(() => anularDelCarroRuta(m.id))

  return (
    <section aria-labelledby="carro-ruta-titulo" className="mt-6">
      <h2
        id="carro-ruta-titulo"
        className="text-sm font-semibold text-slate-500 uppercase tracking-wider mb-3"
      >
        <span aria-hidden="true">🚚</span> Carro de la ruta
      </h2>
      <Card>
        <Alert type="error" message={error} onClose={() => setError('')} />
        <p className="text-sm text-slate-600 mb-3">
          Lo que se carga sale del inventario; lo que sobra vuelve o se queda en el carro. Lo que no
          vuelve se vendió en la ruta. Si el carro se carga la noche anterior, márcalo «para
          mañana».
        </p>

        {conMovimiento.length > 0 ? (
          <table className="w-full text-sm mb-4">
            <caption className="sr-only">Canastas del carro por tipo</caption>
            <thead>
              <tr className="text-left text-slate-500">
                <th scope="col" className="py-1">
                  Tipo
                </th>
                <th scope="col" className="py-1 text-right">
                  De ayer
                </th>
                <th scope="col" className="py-1 text-right">
                  Cargado
                </th>
                <th scope="col" className="py-1 text-right">
                  Devuelto
                </th>
                <th scope="col" className="py-1 text-right">
                  Vendido en ruta
                </th>
                <th scope="col" className="py-1 text-right">
                  Para mañana
                </th>
              </tr>
            </thead>
            <tbody>
              {conMovimiento.map((r) => (
                <tr key={r.tipoProducto} className="border-t border-slate-100">
                  <th scope="row" className="py-1 text-left font-medium text-slate-700">
                    {r.tipoProducto}
                  </th>
                  <td className="py-1 text-right text-slate-500">{r.deAyer}</td>
                  <td className="py-1 text-right">{r.cargado}</td>
                  <td className="py-1 text-right">{r.devuelto}</td>
                  <td className="py-1 text-right font-semibold text-slate-800">{r.vendido}</td>
                  <td className="py-1 text-right text-amber-700">{r.paraManana}</td>
                </tr>
              ))}
            </tbody>
          </table>
        ) : (
          <p className="text-sm text-slate-500 mb-4">Hoy no se ha cargado el carro.</p>
        )}

        {carro.editable && (
          <form onSubmit={registrar} className="grid gap-x-3 sm:grid-cols-2 xl:grid-cols-6">
            <Select
              label="Movimiento"
              value={form.tipo}
              onChange={(e) => setForm((f) => ({ ...f, tipo: e.target.value, ubicacionId: '' }))}
            >
              <option value="CARGA">Cargar al carro</option>
              <option value="DEVOLUCION">Devolver sobrante</option>
            </Select>
            {carga && (
              <Select
                label="Para la ruta de"
                value={form.paraManana ? 'MANANA' : 'HOY'}
                onChange={(e) =>
                  setForm((f) => ({ ...f, paraManana: e.target.value === 'MANANA' }))
                }
              >
                <option value="HOY">Hoy</option>
                <option value="MANANA">Mañana (se carga hoy)</option>
              </Select>
            )}
            <Select
              label="Tipo de huevo"
              value={form.tipoProducto}
              onChange={(e) => setForm((f) => ({ ...f, tipoProducto: e.target.value }))}
            >
              {TIPOS.map((t) => (
                <option key={t} value={t}>
                  {t}
                </option>
              ))}
            </Select>
            <Input
              label="Canastas"
              type="number"
              min="1"
              step="1"
              required
              value={form.cantidad}
              onChange={(e) => setForm((f) => ({ ...f, cantidad: e.target.value }))}
            />
            <Select
              label={carga ? 'Sale de' : 'Vuelve a'}
              value={form.ubicacionId}
              onChange={(e) => setForm((f) => ({ ...f, ubicacionId: e.target.value }))}
            >
              <option value="">🏠 {BODEGA}</option>
              {!carga && <option value={EN_CARRO}>🚚 Se queda en el carro para mañana</option>}
              {activas.map((u) => (
                <option key={u.id} value={u.id}>
                  📦 {u.nombre}
                  {carga ? ` (${u[STOCK[form.tipoProducto]] ?? 0} canastas)` : ''}
                </option>
              ))}
            </Select>
            <div className="flex items-end mb-3">
              <Button type="submit" loading={enviando} className="w-full">
                {carga ? 'Cargar' : 'Devolver'}
              </Button>
            </div>
          </form>
        )}

        {carro.movimientos.length > 0 && (
          <ul className="mt-2 divide-y divide-slate-100 border-t border-slate-200">
            {carro.movimientos.map((m) => {
              let texto
              if (m.tipo === 'CARGA') {
                texto = `Cargó ${m.cantidad} ${m.tipoProducto}${m.paraSiguiente ? ' para mañana' : ''} desde ${nombreDe(m.ubicacionId)}`
              } else if (m.paraSiguiente) {
                texto = `Dejó ${m.cantidad} ${m.tipoProducto} en el carro para mañana`
              } else {
                texto = `Devolvió ${m.cantidad} ${m.tipoProducto} a ${nombreDe(m.ubicacionId)}`
              }
              return (
                <li key={m.id} className="flex items-center justify-between gap-2 py-1 text-sm">
                  <span className="text-slate-700">{texto}</span>
                  {carro.editable && (
                    <Button
                      type="button"
                      variant="secondary"
                      disabled={enviando}
                      onClick={() => anular(m)}
                      aria-label={`Anular: ${texto}`}
                    >
                      Anular
                    </Button>
                  )}
                </li>
              )
            })}
          </ul>
        )}
      </Card>
    </section>
  )
}
