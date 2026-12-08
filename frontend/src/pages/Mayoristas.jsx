import { useEffect, useMemo, useState } from 'react'
import {
  actualizarMayorista,
  anularMovimientoMayorista,
  cambiarEstadoMayorista,
  crearMayorista,
  listarMayoristas,
  movimientosMayorista,
  registrarAbonoMayorista,
  registrarVentaMayorista,
} from '../api/mayoristasApi'
import { obtenerEstadoJornadas } from '../api/jornadasApi'
import { listarUbicaciones } from '../api/ubicacionesApi'
import Alert from '../components/ui/Alert'
import Badge from '../components/ui/Badge'
import Button from '../components/ui/Button'
import Card from '../components/ui/Card'
import Input from '../components/ui/Input'
import Modal from '../components/ui/Modal'
import Select from '../components/ui/Select'
import Spinner from '../components/ui/Spinner'
import { fmt, parsePrecio } from '../utils/fmt'

const TIPOS = ['EXTRA', 'AA', 'A', 'B']
const TIPO_MOV = {
  SALDO_INICIAL: { label: 'Saldo inicial', color: 'slate' },
  VENTA: { label: 'Venta', color: 'amber' },
  ABONO: { label: 'Abono', color: 'emerald' },
}

/** Saldo con su sentido: positivo = debe, negativo = a favor. */
function Saldo({ valor }) {
  const n = Number(valor)
  if (n === 0) return <span className="font-bold text-slate-600">{fmt(0)}</span>
  return n > 0 ? (
    <span className="font-bold text-red-700">{fmt(n)}</span>
  ) : (
    <span className="font-bold text-emerald-700">{fmt(-n)} a favor</span>
  )
}

function FormMayorista({ inicial, onGuardar, guardando }) {
  const [nombre, setNombre] = useState(inicial?.nombre ?? '')
  const [notas, setNotas] = useState(inicial?.notas ?? '')
  const [saldo, setSaldo] = useState('')
  const esNuevo = !inicial
  return (
    <form
      onSubmit={(e) => {
        e.preventDefault()
        onGuardar({
          nombre: nombre.trim(),
          notas: notas.trim() || null,
          ...(esNuevo && saldo ? { saldoInicial: parsePrecio(saldo) } : {}),
        })
      }}
    >
      <Input
        label="Nombre"
        required
        maxLength={100}
        value={nombre}
        onChange={(e) => setNombre(e.target.value)}
      />
      <Input
        label="Notas (opcional)"
        maxLength={300}
        value={notas}
        onChange={(e) => setNotas(e.target.value)}
      />
      {esNuevo && (
        <Input
          label="Saldo que trae del cuaderno (opcional)"
          inputMode="numeric"
          placeholder="0"
          value={saldo}
          onChange={(e) => setSaldo(e.target.value)}
        />
      )}
      <Button type="submit" loading={guardando} className="w-full">
        Guardar
      </Button>
    </form>
  )
}

const STOCK = { EXTRA: 'stockExtra', AA: 'stockAA', A: 'stockA', B: 'stockB' }

/** `ubicaciones`: otras bodegas activas; la venta puede salir de una de ellas. */
function FormVenta({ onGuardar, guardando, ubicaciones = [], desdeInicial = '' }) {
  const [tipoProducto, setTipo] = useState('AA')
  const [cantidad, setCantidad] = useState('')
  const [precio, setPrecio] = useState('')
  const [ubicacionId, setUbicacionId] = useState(desdeInicial)
  const total = (Number(cantidad) || 0) * parsePrecio(precio)
  const origen = ubicaciones.find((u) => String(u.id) === String(ubicacionId))
  return (
    <form
      onSubmit={(e) => {
        e.preventDefault()
        onGuardar({
          tipoProducto,
          cantidad: Number(cantidad),
          precioUnitario: parsePrecio(precio),
          ...(origen ? { ubicacionId: origen.id } : {}),
        })
      }}
    >
      <Select label="Tipo de huevo" value={tipoProducto} onChange={(e) => setTipo(e.target.value)}>
        {TIPOS.map((t) => (
          <option key={t} value={t}>
            {t}
          </option>
        ))}
      </Select>
      {ubicaciones.length > 0 && (
        <Select
          label="Sale de"
          value={ubicacionId}
          onChange={(e) => setUbicacionId(e.target.value)}
        >
          <option value="">Bodega principal</option>
          {ubicaciones.map((u) => (
            <option key={u.id} value={u.id}>
              {u.nombre}
            </option>
          ))}
        </Select>
      )}
      <Input
        label="Canastas"
        type="number"
        min="1"
        max={origen ? origen[STOCK[tipoProducto]] : undefined}
        required
        value={cantidad}
        onChange={(e) => setCantidad(e.target.value)}
      />
      {origen && (
        <p className="text-xs text-slate-500 -mt-2 mb-3">
          Hay {origen[STOCK[tipoProducto]]} de {tipoProducto} en {origen.nombre}
        </p>
      )}
      <Input
        label="Precio acordado por canasta"
        inputMode="numeric"
        required
        value={precio}
        onChange={(e) => setPrecio(e.target.value)}
      />
      <p className="text-sm text-slate-600 mb-3">
        Total: <strong className="text-slate-900">{fmt(total)}</strong> · sale de{' '}
        {origen ? origen.nombre : 'la bodega principal'}
      </p>
      <Button type="submit" loading={guardando} className="w-full">
        Registrar venta
      </Button>
    </form>
  )
}

function FormAbono({ onGuardar, guardando }) {
  const [monto, setMonto] = useState('')
  const [medioPago, setMedio] = useState('TRANSFERENCIA')
  const [descripcion, setDescripcion] = useState('')
  return (
    <form
      onSubmit={(e) => {
        e.preventDefault()
        onGuardar({
          monto: parsePrecio(monto),
          medioPago,
          descripcion: descripcion.trim() || null,
        })
      }}
    >
      <Input
        label="Monto"
        inputMode="numeric"
        required
        value={monto}
        onChange={(e) => setMonto(e.target.value)}
      />
      <Select label="Medio de pago" value={medioPago} onChange={(e) => setMedio(e.target.value)}>
        <option value="TRANSFERENCIA">Transferencia</option>
        <option value="EFECTIVO">Efectivo</option>
      </Select>
      <Input
        label="Nota (opcional)"
        maxLength={300}
        value={descripcion}
        onChange={(e) => setDescripcion(e.target.value)}
      />
      <Button type="submit" loading={guardando} className="w-full">
        Registrar abono
      </Button>
    </form>
  )
}

function ListaMovimientos({ movimientos, fechasEditables, onAnular, nombreUbicacion = {} }) {
  if (movimientos.length === 0) {
    return <p className="text-slate-500 text-sm text-center py-6">Sin movimientos</p>
  }
  return (
    <ul className="divide-y divide-slate-100 max-h-[60vh] overflow-y-auto">
      {movimientos.map((m) => {
        const tipo = TIPO_MOV[m.tipo]
        return (
          <li key={m.id} className="flex items-center justify-between gap-2 py-2">
            <div className="min-w-0">
              <div className="flex items-center gap-2 flex-wrap">
                <Badge color={tipo.color}>{tipo.label}</Badge>
                <span className="text-xs text-slate-500">{m.fecha}</span>
              </div>
              <p className="text-sm text-slate-700 mt-1">
                {m.tipo === 'VENTA'
                  ? `${m.cantidad} ${m.tipoProducto} × ${fmt(m.precioUnitario)}${
                      m.ubicacionId != null
                        ? ` · desde ${nombreUbicacion[m.ubicacionId] ?? 'otra ubicación'}`
                        : ''
                    }`
                  : m.tipo === 'ABONO'
                    ? `${m.medioPago === 'EFECTIVO' ? 'Efectivo' : 'Transferencia'}${m.descripcion ? ` · ${m.descripcion}` : ''}`
                    : m.descripcion}
              </p>
            </div>
            <span className="flex items-center gap-1 shrink-0">
              <span
                className={`font-semibold ${m.tipo === 'ABONO' ? 'text-emerald-700' : 'text-slate-800'}`}
              >
                {m.tipo === 'ABONO' ? '−' : '+'}
                {fmt(m.monto)}
              </span>
              {fechasEditables.includes(m.fecha) && (
                <button
                  type="button"
                  onClick={() => onAnular(m)}
                  aria-label={`Anular ${tipo.label.toLowerCase()} de ${fmt(m.monto)}`}
                  className="min-w-11 min-h-11 rounded-lg text-red-600 hover:bg-red-50"
                >
                  <span aria-hidden="true">✕</span>
                </button>
              )}
            </span>
          </li>
        )
      })}
    </ul>
  )
}

export default function Mayoristas() {
  const [mayoristas, setMayoristas] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [exito, setExito] = useState('')
  const [verInactivos, setVerInactivos] = useState(false)
  const [modal, setModal] = useState(null) // { tipo: 'nuevo'|'editar'|'venta'|'abono'|'movimientos', m }
  const [guardando, setGuardando] = useState(false)
  const [movimientos, setMovimientos] = useState([])
  const [fechasEditables, setFechasEditables] = useState([])
  const [ubicaciones, setUbicaciones] = useState([])
  // Desde Inventario → «Vender desde aquí»: la venta sale de esa ubicación
  const [desde] = useState(() => new URLSearchParams(window.location.search).get('desde') ?? '')

  const cargar = async () => setMayoristas(await listarMayoristas())

  useEffect(() => {
    listarMayoristas()
      .then(setMayoristas)
      .catch((e) => setError(e.message))
      .finally(() => setLoading(false))
    obtenerEstadoJornadas()
      .then((j) => setFechasEditables([j?.abierta?.fecha, j?.enCierre?.fecha].filter(Boolean)))
      .catch(() => setFechasEditables([]))
    listarUbicaciones()
      .then(setUbicaciones)
      .catch(() => setUbicaciones([]))
  }, [])

  const activas = ubicaciones.filter((u) => u.activa)
  const ubicacionDesde = activas.find((u) => String(u.id) === desde)
  const nombreUbicacion = Object.fromEntries(ubicaciones.map((u) => [u.id, u.nombre]))

  const visibles = useMemo(
    () => mayoristas.filter((m) => verInactivos || m.activo),
    [mayoristas, verInactivos],
  )
  const totalSaldo = mayoristas.reduce((a, m) => a + Number(m.saldo), 0)

  const cerrar = () => {
    setModal(null)
    setError('')
  }

  const ejecutar = async (accion, mensaje) => {
    setError('')
    setGuardando(true)
    try {
      await accion()
      setExito(mensaje)
      cerrar()
      await cargar()
    } catch (e) {
      setError(e.message)
    } finally {
      setGuardando(false)
    }
  }

  const abrirMovimientos = async (m) => {
    setMovimientos([])
    setModal({ tipo: 'movimientos', m })
    try {
      setMovimientos(await movimientosMayorista(m.id))
    } catch (e) {
      setError(e.message)
    }
  }

  const anular = async (mov) => {
    if (!window.confirm(`¿Anular este movimiento de ${fmt(mov.monto)}?`)) return
    setError('')
    try {
      await anularMovimientoMayorista(mov.id)
      setMovimientos(await movimientosMayorista(modal.m.id))
      await cargar()
      setExito('Movimiento anulado')
    } catch (e) {
      setError(e.message)
    }
  }

  const cambiarEstado = (m) =>
    ejecutar(
      () => cambiarEstadoMayorista(m.id, !m.activo),
      m.activo ? `${m.nombre} desactivado` : `${m.nombre} activado`,
    )

  const titulos = {
    nuevo: 'Nuevo mayorista',
    editar: `Editar ${modal?.m?.nombre}`,
    venta: `Venta especial · ${modal?.m?.nombre}`,
    abono: `Abono · ${modal?.m?.nombre}`,
    movimientos: `Movimientos · ${modal?.m?.nombre}`,
  }

  return (
    <div>
      <div className="flex flex-wrap items-start justify-between gap-3 mb-4">
        <div>
          <h1 className="text-2xl font-bold text-slate-800">Mayoristas</h1>
          <p className="text-slate-500 text-sm mt-1">
            Cuentas especiales, separadas de los fiados de la bodega
          </p>
        </div>
        <Button onClick={() => setModal({ tipo: 'nuevo' })}>+ Nuevo mayorista</Button>
      </div>

      {/* Con un diálogo abierto el error se muestra dentro de él, donde el usuario lo ve */}
      {!modal && <Alert type="error" message={error} onClose={() => setError('')} />}
      <Alert type="success" message={exito} onClose={() => setExito('')} />
      {ubicacionDesde && (
        <Alert
          type="info"
          message={`Venta desde ${ubicacionDesde.nombre}: toca «Venta» en el mayorista y ya saldrá de ahí.`}
        />
      )}

      <Card className="mb-4 flex flex-wrap items-center justify-between gap-3">
        <div>
          <p className="text-sm text-slate-600">Total que deben los mayoristas</p>
          <p className="text-2xl font-bold text-slate-900">{fmt(totalSaldo)}</p>
        </div>
        <label className="flex items-center gap-2 text-sm text-slate-600 min-h-11">
          <input
            type="checkbox"
            checked={verInactivos}
            onChange={(e) => setVerInactivos(e.target.checked)}
            className="w-4 h-4"
          />
          Ver desactivados
        </label>
      </Card>

      {loading ? (
        <Spinner />
      ) : visibles.length === 0 ? (
        <Card>
          <p className="text-slate-500 text-sm text-center py-6">
            Aún no hay mayoristas. Agrega el primero con “Nuevo mayorista”.
          </p>
        </Card>
      ) : (
        <ul className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-4">
          {visibles.map((m) => (
            <li key={m.id}>
              <Card className={m.activo ? '' : 'opacity-75'}>
                <div className="flex items-start justify-between gap-2 mb-1">
                  <h2 className="font-semibold text-slate-800 break-words min-w-0">{m.nombre}</h2>
                  {!m.activo && <Badge>Desactivado</Badge>}
                </div>
                {m.notas && <p className="text-xs text-slate-500 mb-2">{m.notas}</p>}
                <p className="text-sm text-slate-600">
                  Saldo: <Saldo valor={m.saldo} />
                </p>
                <div className="flex flex-wrap gap-2 mt-3">
                  {m.activo && (
                    <>
                      <Button onClick={() => setModal({ tipo: 'venta', m })}>Venta</Button>
                      <Button variant="success" onClick={() => setModal({ tipo: 'abono', m })}>
                        Abono
                      </Button>
                    </>
                  )}
                  <Button variant="secondary" onClick={() => abrirMovimientos(m)}>
                    Movimientos
                  </Button>
                  <Button variant="secondary" onClick={() => setModal({ tipo: 'editar', m })}>
                    Editar
                  </Button>
                  <Button variant="secondary" onClick={() => cambiarEstado(m)}>
                    {m.activo ? 'Desactivar' : 'Activar'}
                  </Button>
                </div>
              </Card>
            </li>
          ))}
        </ul>
      )}

      <Modal isOpen={modal != null} onClose={cerrar} title={modal ? titulos[modal.tipo] : ''}>
        <Alert type="error" message={error} onClose={() => setError('')} />
        {modal?.tipo === 'nuevo' && (
          <FormMayorista
            guardando={guardando}
            onGuardar={(d) => ejecutar(() => crearMayorista(d), `${d.nombre} agregado`)}
          />
        )}
        {modal?.tipo === 'editar' && (
          <FormMayorista
            inicial={modal.m}
            guardando={guardando}
            onGuardar={(d) =>
              ejecutar(() => actualizarMayorista(modal.m.id, d), 'Cambios guardados')
            }
          />
        )}
        {modal?.tipo === 'venta' && (
          <FormVenta
            guardando={guardando}
            ubicaciones={activas}
            desdeInicial={ubicacionDesde ? desde : ''}
            onGuardar={(d) =>
              ejecutar(async () => {
                await registrarVentaMayorista(modal.m.id, d)
                if (d.ubicacionId) setUbicaciones(await listarUbicaciones())
              }, 'Venta registrada')
            }
          />
        )}
        {modal?.tipo === 'abono' && (
          <FormAbono
            guardando={guardando}
            onGuardar={(d) =>
              ejecutar(() => registrarAbonoMayorista(modal.m.id, d), 'Abono registrado')
            }
          />
        )}
        {modal?.tipo === 'movimientos' && (
          <ListaMovimientos
            nombreUbicacion={nombreUbicacion}
            movimientos={movimientos}
            fechasEditables={fechasEditables}
            onAnular={anular}
          />
        )}
      </Modal>
    </div>
  )
}
