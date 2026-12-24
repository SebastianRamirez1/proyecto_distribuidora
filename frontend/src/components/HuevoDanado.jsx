import { useEffect, useState } from 'react'
import { anotarMerma, anularMerma, mermasPorFecha } from '../api/mermasApi'
import { listarUbicaciones } from '../api/ubicacionesApi'
import Alert from './ui/Alert'
import Button from './ui/Button'
import Card from './ui/Card'
import Input from './ui/Input'
import Select from './ui/Select'

const SUELTOS =
  'Sale del inventario. Los huevos sueltos se anotan cuando completan media canasta (15) o una (30).'

const MOTIVOS = {
  ROTO: { texto: 'Se rompió', ayuda: SUELTOS },
  PODRIDO: { texto: 'Salió podrido', ayuda: SUELTOS },
  CAMBIO_CLIENTE: {
    texto: 'Se lo cambié a un cliente',
    ayuda: 'Sale del inventario el huevo bueno que le diste. La venta queda igual.',
  },
  OTRO: { texto: 'Se perdió por otra cosa', ayuda: SUELTOS },
  REPUESTO: {
    texto: 'El proveedor lo repuso',
    entra: true,
    ayuda:
      'Entra al inventario sin deuda nueva. Si en vez de reponerlo te lo descontó, regístralo en Proveedores → Pagar, sin marcar «Se paga con el dinero del banco».',
  },
}

const TIPOS = {
  EXTRA: 'EXTRA',
  AA: 'AA',
  A: 'A',
  B: 'B',
  EXTRA_MEDIA: '½ EXTRA',
  AA_MEDIA: '½ AA',
}

const esMedia = (tipo) => tipo.endsWith('_MEDIA')
const INICIAL = { motivo: 'ROTO', tipoProducto: 'EXTRA', cantidad: '', ubicacionId: '', nota: '' }

/** «1 canasta EXTRA», «3 medias canastas AA». */
const cuantas = ({ tipoProducto, cantidad }) => {
  const canastas = esMedia(tipoProducto)
    ? cantidad === 1
      ? 'media canasta'
      : 'medias canastas'
    : cantidad === 1
      ? 'canasta'
      : 'canastas'
  return `${cantidad} ${canastas} ${tipoProducto.replace('_MEDIA', '')}`
}

/**
 * Huevo dañado (roto, podrido, cambiado a un cliente) o repuesto por el proveedor. Mueve el
 * inventario y queda anotado en la jornada, así la hoja de liquidación sabe por qué cambió.
 * Sin `fecha` se usa la jornada abierta. `onCambio` se llama tras anotar o anular.
 * `editable` en falso (un día ya cerrado): solo se consulta.
 */
export default function HuevoDanado({ fecha, onCambio, editable = true }) {
  const [mermas, setMermas] = useState([])
  const [ubicaciones, setUbicaciones] = useState([])
  const [form, setForm] = useState(INICIAL)
  const [guardando, setGuardando] = useState(false)
  const [error, setError] = useState('')

  useEffect(() => {
    let vigente = true
    Promise.all([mermasPorFecha(fecha), listarUbicaciones()])
      .then(([m, u]) => {
        if (!vigente) return
        setMermas(m)
        setUbicaciones(u)
      })
      .catch((e) => vigente && setError(e.message))
    return () => {
      vigente = false
    }
  }, [fecha])

  const motivo = MOTIVOS[form.motivo]
  const activas = ubicaciones.filter((u) => u.activa)
  const nombreDe = (id) => ubicaciones.find((u) => u.id === id)?.nombre ?? 'otra ubicación'
  const describir = (m) =>
    `${MOTIVOS[m.motivo].texto}: ${cuantas(m)}${m.ubicacionId ? ` · ${nombreDe(m.ubicacionId)}` : ''}`

  const cambiar = (campo) => (e) => setForm((f) => ({ ...f, [campo]: e.target.value }))

  const aplicar = async (accion) => {
    setError('')
    setGuardando(true)
    try {
      await accion()
      onCambio?.()
      setMermas(await mermasPorFecha(fecha))
    } catch (err) {
      setError(err.message)
    } finally {
      setGuardando(false)
    }
  }

  const handleSubmit = (e) => {
    e.preventDefault()
    const nota = form.nota.trim()
    const data = {
      motivo: form.motivo,
      tipoProducto: form.tipoProducto,
      cantidad: Number(form.cantidad),
      ...(form.ubicacionId ? { ubicacionId: Number(form.ubicacionId) } : {}),
      ...(nota ? { nota } : {}),
    }
    aplicar(async () => {
      await anotarMerma(fecha, data)
      // Ya quedó guardado: se vacía antes de recargar, para no anotarlo dos veces si eso falla
      setForm((f) => ({ ...f, cantidad: '', nota: '' }))
    })
  }

  const handleAnular = (m) => {
    const efecto = MOTIVOS[m.motivo].entra ? 'sale del' : 'vuelve al'
    if (!window.confirm(`¿Anular "${describir(m)}"? El huevo ${efecto} inventario.`)) return
    aplicar(() => anularMerma(m.id))
  }

  return (
    <section aria-labelledby="huevo-danado-titulo">
      <Card>
        <h3 id="huevo-danado-titulo" className="font-semibold text-slate-700 mb-3">
          Huevo dañado o repuesto
        </h3>
        <Alert type="error" message={error} onClose={() => setError('')} />
        {editable && (
          <form onSubmit={handleSubmit}>
            <div className="grid gap-x-3 sm:grid-cols-2">
              <div className="sm:col-span-2">
                <Select label="¿Qué pasó?" value={form.motivo} onChange={cambiar('motivo')}>
                  {Object.entries(MOTIVOS).map(([valor, { texto }]) => (
                    <option key={valor} value={valor}>
                      {texto}
                    </option>
                  ))}
                </Select>
              </div>
              <Select
                label="Tipo de huevo"
                value={form.tipoProducto}
                onChange={cambiar('tipoProducto')}
              >
                {Object.entries(TIPOS).map(([valor, texto]) => (
                  <option key={valor} value={valor}>
                    {texto}
                  </option>
                ))}
              </Select>
              <Input
                label={esMedia(form.tipoProducto) ? 'Medias canastas' : 'Canastas'}
                type="number"
                min="1"
                step="1"
                required
                value={form.cantidad}
                onChange={cambiar('cantidad')}
              />
              {activas.length > 0 && (
                <Select
                  label={motivo.entra ? 'Entra a' : 'Sale de'}
                  value={form.ubicacionId}
                  onChange={cambiar('ubicacionId')}
                >
                  <option value="">Bodega principal</option>
                  {activas.map((u) => (
                    <option key={u.id} value={u.id}>
                      {u.nombre}
                    </option>
                  ))}
                </Select>
              )}
              <Input
                label="Nota (opcional)"
                placeholder="Quién o cómo"
                maxLength={100}
                value={form.nota}
                onChange={cambiar('nota')}
              />
            </div>
            <p className="text-sm text-slate-600 mb-3">{motivo.ayuda}</p>
            <Button type="submit" loading={guardando}>
              {motivo.entra ? 'Sumar al inventario' : 'Sacar del inventario'}
            </Button>
          </form>
        )}
        {mermas.length === 0 ? (
          <p className="text-slate-500 text-sm text-center py-3">Nada anotado este día</p>
        ) : (
          <ul className="mt-3 divide-y divide-slate-100 border-t border-slate-200">
            {mermas.map((m) => (
              <li key={m.id} className="flex items-center justify-between gap-2 py-1 text-sm">
                <span className="text-slate-700 min-w-0 break-words">
                  {describir(m)}
                  {m.nota && <span className="block text-xs text-slate-500">{m.nota}</span>}
                </span>
                {editable && (
                  <Button
                    type="button"
                    variant="secondary"
                    disabled={guardando}
                    onClick={() => handleAnular(m)}
                    aria-label={`Anular: ${describir(m)}`}
                  >
                    Anular
                  </Button>
                )}
              </li>
            ))}
          </ul>
        )}
      </Card>
    </section>
  )
}
