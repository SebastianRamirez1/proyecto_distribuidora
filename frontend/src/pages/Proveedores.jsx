import { useEffect, useMemo, useState } from 'react'
import {
  actualizarProveedor,
  anularMovimientoProveedor,
  cambiarEstadoProveedor,
  crearProveedor,
  listarProveedores,
  movimientosProveedor,
  registrarCargoProveedor,
  registrarPagoProveedor,
} from '../api/proveedoresApi'
import { obtenerBancoDia } from '../api/bancoApi'
import { obtenerEstadoJornadas } from '../api/jornadasApi'
import CalculadoraCarro from '../components/CalculadoraCarro'
import Alert from '../components/ui/Alert'
import Badge from '../components/ui/Badge'
import Button from '../components/ui/Button'
import Card from '../components/ui/Card'
import Input from '../components/ui/Input'
import Modal from '../components/ui/Modal'
import Spinner from '../components/ui/Spinner'
import { fmt, fmtMiles, parsePrecio } from '../utils/fmt'

const TIPO_MOV = {
  SALDO_INICIAL: { label: 'Deuda inicial', color: 'slate' },
  CARGO: { label: 'Deuda nueva', color: 'red' },
  PAGO: { label: 'Pago', color: 'emerald' },
}

function FormProveedor({ inicial, onGuardar, guardando }) {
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
          label="Lo que se le debe según el cuaderno (opcional)"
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

/**
 * Deuda nueva (esPago = false) o pago al proveedor (esPago = true). En el pago, `banco` es el banco
 * del día ({ disponible, sinSaldoInicial }) o null si no se pudo consultar.
 */
function FormMovimiento({ esPago, banco, onGuardar, guardando }) {
  const [monto, setMonto] = useState('')
  const [descripcion, setDescripcion] = useState('')
  const [desdeBanco, setDesdeBanco] = useState(true)
  const valor = parsePrecio(monto)
  const superaBanco = esPago && desdeBanco && banco != null && valor > banco.disponible
  return (
    <form
      onSubmit={(e) => {
        e.preventDefault()
        if (
          superaBanco &&
          !window.confirm(
            `El banco de hoy tiene ${fmt(banco.disponible)} y el pago es de ${fmt(valor)}: quedaría en negativo.\n\n¿Registrar el pago igual?`,
          )
        )
          return
        onGuardar({
          monto: valor,
          descripcion: descripcion.trim() || null,
          ...(esPago ? { desdeBanco } : {}),
        })
      }}
    >
      {esPago && desdeBanco && banco && (
        <div className="rounded-lg bg-blue-50 px-3 py-2 mb-3 text-sm" aria-live="polite">
          <div className="flex justify-between gap-2">
            <span className="text-slate-700">Disponible en el banco hoy</span>
            <span
              className={`font-bold ${banco.disponible < 0 ? 'text-red-700' : 'text-blue-800'}`}
            >
              {fmt(banco.disponible)}
            </span>
          </div>
          {banco.sinSaldoInicial && (
            <p className="text-xs text-slate-500 mt-1">
              Sin contar el saldo inicial: se pone al guardar el primer banco en Liquidación.
            </p>
          )}
          {superaBanco && (
            <p className="text-xs text-red-700 mt-1">
              El pago es mayor que lo que hay en el banco.
            </p>
          )}
        </div>
      )}
      {!esPago && <CalculadoraCarro onUsarCosto={(c) => setMonto(fmtMiles(c))} />}
      <Input
        label="Monto"
        inputMode="numeric"
        required
        value={monto}
        onChange={(e) => setMonto(e.target.value)}
      />
      <Input
        label={esPago ? 'Nota (opcional)' : 'Concepto (ej. carro de huevo)'}
        maxLength={300}
        value={descripcion}
        onChange={(e) => setDescripcion(e.target.value)}
      />
      {esPago && (
        <label className="flex items-start gap-2 text-sm text-slate-700 mb-3 min-h-11">
          <input
            type="checkbox"
            checked={desdeBanco}
            onChange={(e) => setDesdeBanco(e.target.checked)}
            className="w-4 h-4 mt-0.5"
          />
          <span>
            Se paga con el dinero del banco
            <span className="block text-xs text-slate-500">
              Si lo marcas, se restará del banco del día
            </span>
          </span>
        </label>
      )}
      <Button
        type="submit"
        variant={esPago ? 'success' : 'primary'}
        loading={guardando}
        className="w-full"
      >
        {esPago ? 'Registrar pago' : 'Registrar deuda'}
      </Button>
    </form>
  )
}

function ListaMovimientos({ movimientos, fechasEditables, onAnular }) {
  if (movimientos.length === 0) {
    return <p className="text-slate-500 text-sm text-center py-6">Sin movimientos</p>
  }
  return (
    <ul className="divide-y divide-slate-100 max-h-[60vh] overflow-y-auto">
      {movimientos.map((m) => {
        const tipo = TIPO_MOV[m.tipo]
        const esPago = m.tipo === 'PAGO'
        return (
          <li key={m.id} className="flex items-center justify-between gap-2 py-2">
            <div className="min-w-0">
              <div className="flex items-center gap-2 flex-wrap">
                <Badge color={tipo.color}>{tipo.label}</Badge>
                {esPago && (
                  <Badge color={m.desdeBanco ? 'blue' : 'slate'}>
                    {m.desdeBanco ? 'Del banco' : 'Otro dinero'}
                  </Badge>
                )}
                <span className="text-xs text-slate-500">{m.fecha}</span>
              </div>
              {m.descripcion && <p className="text-sm text-slate-700 mt-1">{m.descripcion}</p>}
            </div>
            <span className="flex items-center gap-1 shrink-0">
              <span className={`font-semibold ${esPago ? 'text-emerald-700' : 'text-slate-800'}`}>
                {esPago ? '−' : '+'}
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

export default function Proveedores() {
  const [proveedores, setProveedores] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [exito, setExito] = useState('')
  const [verInactivos, setVerInactivos] = useState(false)
  const [modal, setModal] = useState(null) // { tipo: 'nuevo'|'editar'|'cargo'|'pago'|'movimientos', p }
  const [guardando, setGuardando] = useState(false)
  const [movimientos, setMovimientos] = useState([])
  const [fechasEditables, setFechasEditables] = useState([])
  const [fechaAbierta, setFechaAbierta] = useState(null)
  const [banco, setBanco] = useState(null)

  const cargar = async () => setProveedores(await listarProveedores())

  useEffect(() => {
    listarProveedores()
      .then(setProveedores)
      .catch((e) => setError(e.message))
      .finally(() => setLoading(false))
    obtenerEstadoJornadas()
      .then((j) => {
        setFechasEditables([j?.abierta?.fecha, j?.enCierre?.fecha].filter(Boolean))
        setFechaAbierta(j?.abierta?.fecha ?? null)
      })
      .catch(() => setFechasEditables([]))
  }, [])

  const visibles = useMemo(
    () => proveedores.filter((p) => verInactivos || p.activo),
    [proveedores, verInactivos],
  )
  const totalDeuda = proveedores.reduce((a, p) => a + Number(p.saldo), 0)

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

  const abrirMovimientos = async (p) => {
    setMovimientos([])
    setModal({ tipo: 'movimientos', p })
    try {
      setMovimientos(await movimientosProveedor(p.id))
    } catch (e) {
      setError(e.message)
    }
  }

  // Lo que queda en el banco del día con los pagos ya registrados, para saber cuánto se puede abonar
  const abrirPago = async (p) => {
    setBanco(null)
    setModal({ tipo: 'pago', p })
    if (!fechaAbierta) return
    try {
      const b = await obtenerBancoDia(fechaAbierta)
      setBanco({
        disponible: Number(b.disponible),
        sinSaldoInicial: b.requiereSaldoInicial && !b.guardado,
      })
    } catch {
      setBanco(null)
    }
  }

  const anular = async (mov) => {
    if (!window.confirm(`¿Anular este movimiento de ${fmt(mov.monto)}?`)) return
    setError('')
    try {
      await anularMovimientoProveedor(mov.id)
      setMovimientos(await movimientosProveedor(modal.p.id))
      await cargar()
      setExito('Movimiento anulado')
    } catch (e) {
      setError(e.message)
    }
  }

  const titulos = {
    nuevo: 'Nuevo proveedor',
    editar: `Editar ${modal?.p?.nombre}`,
    cargo: `Deuda nueva · ${modal?.p?.nombre}`,
    pago: `Pago · ${modal?.p?.nombre}`,
    movimientos: `Movimientos · ${modal?.p?.nombre}`,
  }

  return (
    <div>
      <div className="flex flex-wrap items-start justify-between gap-3 mb-4">
        <div>
          <h1 className="text-2xl font-bold text-slate-800">Proveedores</h1>
          <p className="text-slate-500 text-sm mt-1">
            Lo que se les debe por carros de huevo y otras compras grandes
          </p>
        </div>
        <Button onClick={() => setModal({ tipo: 'nuevo' })}>+ Nuevo proveedor</Button>
      </div>

      {!modal && <Alert type="error" message={error} onClose={() => setError('')} />}
      <Alert type="success" message={exito} onClose={() => setExito('')} />

      <Card className="mb-4 flex flex-wrap items-center justify-between gap-3">
        <div>
          <p className="text-sm text-slate-600">Total que se debe a proveedores</p>
          <p className="text-2xl font-bold text-red-700">{fmt(totalDeuda)}</p>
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
            Aún no hay proveedores. Agrega el primero con “Nuevo proveedor”.
          </p>
        </Card>
      ) : (
        <ul className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-4">
          {visibles.map((p) => (
            <li key={p.id}>
              <Card className={p.activo ? '' : 'opacity-75'}>
                <div className="flex items-start justify-between gap-2 mb-1">
                  <h2 className="font-semibold text-slate-800 break-words min-w-0">{p.nombre}</h2>
                  {!p.activo && <Badge>Desactivado</Badge>}
                </div>
                {p.notas && <p className="text-xs text-slate-500 mb-2">{p.notas}</p>}
                <p className="text-sm text-slate-600">
                  Se le debe:{' '}
                  <span
                    className={`font-bold ${Number(p.saldo) > 0 ? 'text-red-700' : 'text-slate-600'}`}
                  >
                    {fmt(p.saldo)}
                  </span>
                </p>
                <div className="flex flex-wrap gap-2 mt-3">
                  {p.activo && (
                    <>
                      <Button onClick={() => setModal({ tipo: 'cargo', p })}>Deuda nueva</Button>
                      <Button
                        variant="success"
                        onClick={() => abrirPago(p)}
                        disabled={Number(p.saldo) <= 0}
                      >
                        Pagar
                      </Button>
                    </>
                  )}
                  <Button variant="secondary" onClick={() => abrirMovimientos(p)}>
                    Movimientos
                  </Button>
                  <Button variant="secondary" onClick={() => setModal({ tipo: 'editar', p })}>
                    Editar
                  </Button>
                  <Button
                    variant="secondary"
                    onClick={() =>
                      ejecutar(
                        () => cambiarEstadoProveedor(p.id, !p.activo),
                        p.activo ? `${p.nombre} desactivado` : `${p.nombre} activado`,
                      )
                    }
                  >
                    {p.activo ? 'Desactivar' : 'Activar'}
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
          <FormProveedor
            guardando={guardando}
            onGuardar={(d) => ejecutar(() => crearProveedor(d), `${d.nombre} agregado`)}
          />
        )}
        {modal?.tipo === 'editar' && (
          <FormProveedor
            inicial={modal.p}
            guardando={guardando}
            onGuardar={(d) =>
              ejecutar(() => actualizarProveedor(modal.p.id, d), 'Cambios guardados')
            }
          />
        )}
        {modal?.tipo === 'cargo' && (
          <FormMovimiento
            guardando={guardando}
            onGuardar={(d) =>
              ejecutar(() => registrarCargoProveedor(modal.p.id, d), 'Deuda registrada')
            }
          />
        )}
        {modal?.tipo === 'pago' && (
          <FormMovimiento
            esPago
            banco={banco}
            guardando={guardando}
            onGuardar={(d) =>
              ejecutar(() => registrarPagoProveedor(modal.p.id, d), 'Pago registrado')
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
    </div>
  )
}
