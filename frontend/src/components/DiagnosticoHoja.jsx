import { fmt } from '../utils/fmt'

// Dónde se corrige cada hallazgo: otra pantalla o un paso de esta misma página
const DESTINOS = {
  PROVEEDORES: { href: '/proveedores', texto: 'Ir a Proveedores' },
  INVENTARIO: { href: '/inventario', texto: 'Ir a Inventario' },
  CONTEO: { href: '#paso-2', texto: 'Ir al conteo (paso 2)' },
  GASTOS: { href: '/reportes', texto: 'Ir a los gastos' },
  RETIROS: { href: '#paso-4', texto: 'Ir a retiros (paso 4)' },
  MONEDAS: { href: '#monedas-titulo', texto: 'Ir a monedas (paso 4)' },
  BANCO: { href: '#paso-5', texto: 'Ir al banco (paso 5)' },
  MENUDA: { href: '#hoja-MENUDA_CONTADA', texto: 'Ir a la menuda' },
}

const conSigno = (n) => `${n > 0 ? '+ ' : n < 0 ? '− ' : ''}${fmt(Math.abs(n))}`

/**
 * Lo que la app encontró al cruzar lo sin explicar con lo registrado en el día: qué pasó, cuánto
 * pesa en la hoja y dónde se corrige. Del hallazgo de más peso al de menos.
 */
export default function DiagnosticoHoja({ hallazgos, guardada }) {
  if (hallazgos.length === 0) return null
  return (
    <section
      aria-labelledby="diagnostico-titulo"
      className="mt-3 rounded-lg border border-amber-200 bg-amber-50 p-3"
    >
      <h3 id="diagnostico-titulo" className="text-sm font-semibold text-slate-800 mb-2">
        <span aria-hidden="true">🔎</span> Dónde revisar
      </h3>
      <ol className="space-y-3">
        {hallazgos.map((h, i) => {
          const destino = DESTINOS[h.donde]
          return (
            <li key={`${h.tipo}-${i}`} className="text-sm">
              <div className="flex items-start justify-between gap-3">
                <p className="text-slate-800">{h.mensaje}</p>
                <span
                  className={`shrink-0 font-semibold ${Number(h.monto) < 0 ? 'text-red-700' : 'text-amber-800'}`}
                  title="Efecto en lo sin explicar"
                >
                  {conSigno(Number(h.monto))}
                </span>
              </div>
              <p className="text-slate-600 mt-0.5">{h.accion}</p>
              {destino && (
                <a
                  href={destino.href}
                  className="inline-flex items-center min-h-11 text-amber-700 font-medium hover:underline"
                >
                  {destino.texto} →
                </a>
              )}
            </li>
          )
        })}
      </ol>
      {!guardada && (
        <p className="text-xs text-slate-500 mt-2">
          Para que también revise la menuda que escribiste, guarda la hoja.
        </p>
      )}
    </section>
  )
}
