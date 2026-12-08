import { useEffect, useMemo, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import {
  anularMovimientoUbicacion,
  cambiarEstadoUbicacion,
  crearUbicacion,
  listarUbicaciones,
  movimientosUbicacion,
  registrarMovimientoUbicacion,
  renombrarUbicacion,
} from '../api/ubicacionesApi'
import { obtenerEstadoJornadas } from '../api/jornadasApi'
import { registrarEnCarroRuta } from '../api/rutaApi'
import Alert from './ui/Alert'
import Badge from './ui/Badge'
import Button from './ui/Button'
import Card from './ui/Card'
import Input from './ui/Input'
import Modal from './ui/Modal'
import Select from './ui/Select'

const TIPOS = [
  { key: 'EXTRA', campo: 'stockExtra' },
  { key: 'AA', campo: 'stockAA' },
  { key: 'A', campo: 'stockA' },
  { key: 'B', campo: 'stockB' },
]

// Textos de origen/destino según se deje o se saque huevo
const OPCIONES = {
  ENTRADA: {
    titulo: 'Dejar huevo',
    pregunta: '¿De dónde viene el huevo?',
    bodega: 'De la bodega principal (baja su inventario)',
    fuera: 'De fuera: descarga de un carro, sobrante de la ruta…',
    boton: 'Dejar huevo',
  },
  SALIDA: {
    titulo: 'Sacar huevo',
    pregunta: '¿A dónde va el huevo?',
    bodega: 'A la bodega principal (sube su inventario)',
    fuera: 'Fuera: domicilios, ruta…',
    boton: 'Sacar huevo',
  },
}

function FormNombre({ inicial = '', onGuardar, guardando }) {
  const [nombre, setNombre] = useState(inicial)
  return (
    <form
      onSubmit={(e) => {
        e.preventDefault()
        onGuardar(nombre.trim())
      }}
    >
      <Input
        label="Nombre"
        placeholder="Minibodega, Casa…"
        required
        maxLength={100}
        value={nombre}
        onChange={(e) => setNombre(e.target.value)}
      />
      <Button type="submit" loading={guardando} className="w-full">
        Guardar
      </Button>
    </form>
  )
}

function FormMovimiento({ tipo, ubicacion, onGuardar, guardando }) {
  const textos = OPCIONES[tipo]
  const [tipoProducto, setTipoProducto] = useState('AA')
  const [cantidad, setCantidad] = useState('')
  const [conBodega, setConBodega] = useState(false)
  const [descripcion, setDescripcion] = useState('')
  const disponible = ubicacion[TIPOS.find((t) => t.key === tipoProducto).campo]
  return (
    <form
      onSubmit={(e) => {
        e.preventDefault()
        onGuardar({
          tipo,
          tipoProducto,
          cantidad: Number(cantidad),
          conBodega,
          descripcion: descripcion.trim() || null,
        })
      }}
    >
      <Select
        label="Tipo de huevo"
        value={tipoProducto}
        onChange={(e) => setTipoProducto(e.target.value)}
      >
        {TIPOS.map(({ key }) => (
          <option key={key} value={key}>
            {key}
          </option>
        ))}
      </Select>
      <Input
        label="Canastas"
        type="number"
        min="1"
        max={tipo === 'SALIDA' ? disponible : undefined}
        required
        value={cantidad}
        onChange={(e) => setCantidad(e.target.value)}
      />
      {tipo === 'SALIDA' && (
        <p className="text-xs text-slate-500 -mt-2 mb-3">
          Hay {disponible} de {tipoProducto} en {ubicacion.nombre}
        </p>
      )}
      <fieldset className="mb-3">
        <legend className="label">{textos.pregunta}</legend>
        {[
          { valor: false, texto: textos.fuera },
          { valor: true, texto: textos.bodega },
        ].map(({ valor, texto }) => (
          <label
            key={String(valor)}
            className="flex items-center gap-2 text-sm text-slate-700 min-h-11"
          >
            <input
              type="radio"
              name="origen"
              checked={conBodega === valor}
              onChange={() => setConBodega(valor)}
              className="w-4 h-4"
            />
            {texto}
          </label>
        ))}
      </fieldset>
      <Input
        label="Nota (opcional)"
        maxLength={300}
        value={descripcion}
        onChange={(e) => setDescripcion(e.target.value)}
      />
      <Button type="submit" loading={guardando} className="w-full">
        {textos.boton}
      </Button>
    </form>
  )
}

/**
 * Huevo que sale de esta ubicación vendido: venta de la bodega (domicilio), la ruta que sacó de
 * aquí (carga del carro) o venta a un mayorista. Las ventas se terminan en su pantalla con la
 * ubicación ya elegida; lo de la ruta se registra aquí mismo como carga del carro.
 */
function FormVender({ ubicacion, fechaAbierta, onIr, onRuta, guardando }) {
  const [opcion, setOpcion] = useState(null)
  const [tipoProducto, setTipoProducto] = useState('AA')
  const [cantidad, setCantidad] = useState('')
  const disponible = ubicacion[TIPOS.find((t) => t.key === tipoProducto).campo]

  if (opcion === 'ruta') {
    return (
      <form
        onSubmit={(e) => {
          e.preventDefault()
          onRuta({
            tipo: 'CARGA',
            tipoProducto,
            cantidad: Number(cantidad),
            ubicacionId: ubicacion.id,
          })
        }}
      >
        <p className="text-sm text-slate-600 mb-3">
          Se anota como carga del carro de la ruta de hoy: lo que la ruta venda se cuenta en su
          cierre.
        </p>
        <Select
          label="Tipo de huevo"
          value={tipoProducto}
          onChange={(e) => setTipoProducto(e.target.value)}
        >
          {TIPOS.map(({ key }) => (
            <option key={key} value={key}>
              {key}
            </option>
          ))}
        </Select>
        <Input
          label="Canastas"
          type="number"
          min="1"
          max={disponible}
          required
          value={cantidad}
          onChange={(e) => setCantidad(e.target.value)}
        />
        <p className="text-xs text-slate-500 -mt-2 mb-3">
          Hay {disponible} de {tipoProducto} en {ubicacion.nombre}
        </p>
        <div className="flex gap-2">
          <Button type="button" variant="secondary" onClick={() => setOpcion(null)}>
            Atrás
          </Button>
          <Button type="submit" loading={guardando} className="flex-1">
            Anotar en el carro de la ruta
          </Button>
        </div>
      </form>
    )
  }

  const opciones = [
    {
      key: 'bodega',
      icono: '🏪',
      titulo: 'Venta de la bodega',
      detalle: 'Un domicilio o un cliente: se registra en Ventas.',
      accion: () => onIr(`/ventas?desde=${ubicacion.id}`),
    },
    {
      key: 'ruta',
      icono: '🚚',
      titulo: 'La ruta sacó de aquí',
      detalle: fechaAbierta
        ? 'Cuenta como carga del carro de la ruta de hoy.'
        : 'Abre la jornada para anotarlo en el carro de la ruta.',
      accion: () => setOpcion('ruta'),
      deshabilitada: !fechaAbierta,
    },
    {
      key: 'mayorista',
      icono: '🤝',
      titulo: 'Venta a un mayorista',
      detalle: 'Queda en la cuenta del mayorista: se registra en Mayoristas.',
      accion: () => onIr(`/mayoristas?desde=${ubicacion.id}`),
    },
  ]
  return (
    <div>
      <p className="text-sm text-slate-600 mb-3">¿Quién se lleva el huevo de {ubicacion.nombre}?</p>
      <ul className="space-y-2">
        {opciones.map((o) => (
          <li key={o.key}>
            <button
              type="button"
              onClick={o.accion}
              disabled={o.deshabilitada}
              className="w-full min-h-11 text-left rounded-xl border border-slate-200 p-3 hover:border-amber-400 hover:bg-amber-50 disabled:opacity-50 disabled:hover:bg-transparent disabled:hover:border-slate-200"
            >
              <span className="flex items-center gap-3">
                <span aria-hidden="true" className="text-2xl">
                  {o.icono}
                </span>
                <span>
                  <span className="block font-semibold text-slate-800">{o.titulo}</span>
                  <span className="block text-xs text-slate-500">{o.detalle}</span>
                </span>
              </span>
            </button>
          </li>
        ))}
      </ul>
    </div>
  )
}

function ListaMovimientos({ movimientos, fechasEditables, onAnular }) {
  if (movimientos.length === 0) {
    return <p className="text-slate-500 text-sm text-center py-6">Sin movimientos</p>
  }
  return (
    <ul className="divide-y divide-slate-100 max-h-[60vh] overflow-y-auto">
      {movimientos.map((m) => {
        const entra = m.tipo === 'ENTRADA'
        const lugar = m.conBodega ? 'la bodega principal' : 'fuera'
        return (
          <li key={m.id} className="flex items-center justify-between gap-2 py-2">
            <div className="min-w-0">
              <div className="flex items-center gap-2 flex-wrap">
                <Badge color={entra ? 'emerald' : 'amber'}>{entra ? 'Dejó' : 'Sacó'}</Badge>
                <span className="text-xs text-slate-500">{m.fecha}</span>
              </div>
              <p className="text-sm text-slate-700 mt-1">
                {m.cantidad} {m.tipoProducto} · {entra ? 'desde' : 'hacia'} {lugar}
                {m.descripcion ? ` · ${m.descripcion}` : ''}
              </p>
            </div>
            {fechasEditables.includes(m.fecha) && (
              <button
                type="button"
                onClick={() => onAnular(m)}
                aria-label={`Anular movimiento de ${m.cantidad} ${m.tipoProducto}`}
                className="min-w-11 min-h-11 rounded-lg text-red-600 hover:bg-red-50 shrink-0"
              >
                <span aria-hidden="true">✕</span>
              </button>
            )}
          </li>
        )
      })}
    </ul>
  )
}

/**
 * Huevo guardado fuera de la bodega principal (minibodega, casa…).
 * `onCambioBodega` se llama cuando un movimiento cambia el inventario de la bodega.
 */
export default function OtrasUbicaciones({ onCambioBodega }) {
  const [ubicaciones, setUbicaciones] = useState([])
  const [verInactivas, setVerInactivas] = useState(false)
  const [modal, setModal] = useState(null) // { tipo: 'nueva'|'renombrar'|'ENTRADA'|'SALIDA'|'movimientos', u }
  const [guardando, setGuardando] = useState(false)
  const [error, setError] = useState('')
  const [exito, setExito] = useState('')
  const [movimientos, setMovimientos] = useState([])
  const [fechasEditables, setFechasEditables] = useState([])
  const [fechaAbierta, setFechaAbierta] = useState(null)
  const navigate = useNavigate()

  const cargar = async () => setUbicaciones(await listarUbicaciones())

  useEffect(() => {
    listarUbicaciones()
      .then(setUbicaciones)
      .catch((e) => setError(e.message))
    obtenerEstadoJornadas()
      .then((j) => {
        setFechasEditables([j?.abierta?.fecha, j?.enCierre?.fecha].filter(Boolean))
        setFechaAbierta(j?.abierta?.fecha ?? null)
      })
      .catch(() => setFechasEditables([]))
  }, [])

  const visibles = useMemo(
    () => ubicaciones.filter((u) => verInactivas || u.activa),
    [ubicaciones, verInactivas],
  )

  const cerrar = () => {
    setModal(null)
    setError('')
  }

  const ejecutar = async (accion, mensaje, tocaBodega = false) => {
    setError('')
    setGuardando(true)
    try {
      await accion()
      setExito(mensaje)
      cerrar()
      await cargar()
      if (tocaBodega) onCambioBodega?.()
    } catch (e) {
      setError(e.message)
    } finally {
      setGuardando(false)
    }
  }

  const abrirMovimientos = async (u) => {
    setMovimientos([])
    setModal({ tipo: 'movimientos', u })
    try {
      setMovimientos(await movimientosUbicacion(u.id))
    } catch (e) {
      setError(e.message)
    }
  }

  const anular = async (m) => {
    if (!window.confirm(`¿Anular el movimiento de ${m.cantidad} ${m.tipoProducto}?`)) return
    setError('')
    try {
      await anularMovimientoUbicacion(m.id)
      setMovimientos(await movimientosUbicacion(modal.u.id))
      await cargar()
      if (m.conBodega) onCambioBodega?.()
      setExito('Movimiento anulado')
    } catch (e) {
      setError(e.message)
    }
  }

  const titulo = modal
    ? {
        nueva: 'Nueva ubicación',
        renombrar: `Renombrar ${modal.u?.nombre}`,
        ENTRADA: `Dejar huevo · ${modal.u?.nombre}`,
        SALIDA: `Sacar huevo · ${modal.u?.nombre}`,
        vender: `Vender desde ${modal.u?.nombre}`,
        movimientos: `Movimientos · ${modal.u?.nombre}`,
      }[modal.tipo]
    : ''

  return (
    <section aria-labelledby="ubicaciones-titulo" className="mt-8">
      <div className="flex flex-wrap items-center justify-between gap-3 mb-3">
        <h2
          id="ubicaciones-titulo"
          className="text-sm font-semibold text-slate-500 uppercase tracking-wider"
        >
          Otras ubicaciones
        </h2>
        <div className="flex flex-wrap items-center gap-3">
          <label className="flex items-center gap-2 text-sm text-slate-600 min-h-11">
            <input
              type="checkbox"
              checked={verInactivas}
              onChange={(e) => setVerInactivas(e.target.checked)}
              className="w-4 h-4"
            />
            Ver desactivadas
          </label>
          <Button variant="secondary" onClick={() => setModal({ tipo: 'nueva' })}>
            + Nueva ubicación
          </Button>
        </div>
      </div>

      {!modal && <Alert type="error" message={error} onClose={() => setError('')} />}
      <Alert type="success" message={exito} onClose={() => setExito('')} />

      {visibles.length === 0 ? (
        <Card>
          <p className="text-slate-500 text-sm text-center py-4">
            Sin ubicaciones. Agrega la minibodega o la casa para llevar el control del huevo que se
            guarda ahí.
          </p>
        </Card>
      ) : (
        <ul className="grid grid-cols-1 md:grid-cols-2 gap-4">
          {visibles.map((u) => (
            <li key={u.id}>
              <Card className={u.activa ? '' : 'opacity-75'}>
                <div className="flex items-start justify-between gap-2 mb-2">
                  <h3 className="font-semibold text-slate-800 break-words min-w-0">{u.nombre}</h3>
                  {u.activa ? (
                    <span className="text-sm text-slate-600 shrink-0">{u.total} canastas</span>
                  ) : (
                    <Badge>Desactivada</Badge>
                  )}
                </div>
                <dl className="grid grid-cols-4 gap-2 text-center mb-3">
                  {TIPOS.map(({ key, campo }) => (
                    <div key={key} className="bg-slate-50 rounded-lg py-2">
                      <dt className="text-xs text-slate-500">{key}</dt>
                      <dd className="font-bold text-slate-800">{u[campo]}</dd>
                    </div>
                  ))}
                </dl>
                <div className="flex flex-wrap gap-2">
                  {u.activa && (
                    <>
                      <Button onClick={() => setModal({ tipo: 'ENTRADA', u })}>Dejar huevo</Button>
                      <Button
                        variant="secondary"
                        onClick={() => setModal({ tipo: 'SALIDA', u })}
                        disabled={u.total === 0}
                      >
                        Sacar huevo
                      </Button>
                      <Button
                        variant="secondary"
                        onClick={() => setModal({ tipo: 'vender', u })}
                        disabled={u.total === 0}
                      >
                        Vender desde aquí
                      </Button>
                    </>
                  )}
                  <Button variant="secondary" onClick={() => abrirMovimientos(u)}>
                    Movimientos
                  </Button>
                  <Button variant="secondary" onClick={() => setModal({ tipo: 'renombrar', u })}>
                    Renombrar
                  </Button>
                  <Button
                    variant="secondary"
                    onClick={() =>
                      ejecutar(
                        () => cambiarEstadoUbicacion(u.id, !u.activa),
                        u.activa ? `${u.nombre} desactivada` : `${u.nombre} activada`,
                      )
                    }
                  >
                    {u.activa ? 'Desactivar' : 'Activar'}
                  </Button>
                </div>
              </Card>
            </li>
          ))}
        </ul>
      )}

      <Modal isOpen={modal != null} onClose={cerrar} title={titulo}>
        <Alert type="error" message={error} onClose={() => setError('')} />
        {modal?.tipo === 'nueva' && (
          <FormNombre
            guardando={guardando}
            onGuardar={(n) => ejecutar(() => crearUbicacion(n), `${n} agregada`)}
          />
        )}
        {modal?.tipo === 'renombrar' && (
          <FormNombre
            inicial={modal.u.nombre}
            guardando={guardando}
            onGuardar={(n) => ejecutar(() => renombrarUbicacion(modal.u.id, n), 'Nombre cambiado')}
          />
        )}
        {(modal?.tipo === 'ENTRADA' || modal?.tipo === 'SALIDA') && (
          <FormMovimiento
            tipo={modal.tipo}
            ubicacion={modal.u}
            guardando={guardando}
            onGuardar={(d) =>
              ejecutar(
                () => registrarMovimientoUbicacion(modal.u.id, d),
                'Movimiento registrado',
                d.conBodega,
              )
            }
          />
        )}
        {modal?.tipo === 'vender' && (
          <FormVender
            ubicacion={modal.u}
            fechaAbierta={fechaAbierta}
            guardando={guardando}
            onIr={navigate}
            onRuta={(d) =>
              ejecutar(
                () => registrarEnCarroRuta(fechaAbierta, d),
                `Anotado en el carro de la ruta: ${d.cantidad} ${d.tipoProducto} de ${modal.u.nombre}`,
              )
            }
          />
        )}
        {modal?.tipo === 'movimientos' && (
          <ListaMovimientos
            movimientos={movimientos}
            fechasEditables={fechasEditables}
            onAnular={anular}
          />
        )}
      </Modal>
    </section>
  )
}
