import { pasoActual } from '../utils/pasosLiquidacion'

/**
 * Guía de la liquidación: los bloques en orden, numerados y con su estado, para que se vea qué
 * hacer primero y qué falta.
 *
 * Estados: 'hecho' (guardado), 'pendiente' (obligatorio y falta), 'revisar' (guardado pero cambió
 * algo después), 'opcional' (solo si aplica hoy) y 'bloqueado' (espera a otros pasos).
 */

const ESTILO = {
  hecho: {
    circulo: 'bg-emerald-600 text-white border-emerald-600',
    etiqueta: 'bg-emerald-50 text-emerald-700',
    texto: 'Listo',
  },
  pendiente: {
    circulo: 'bg-white text-amber-700 border-amber-400',
    etiqueta: 'bg-amber-50 text-amber-700',
    texto: 'Falta',
  },
  revisar: {
    circulo: 'bg-white text-red-700 border-red-400',
    etiqueta: 'bg-red-50 text-red-700',
    texto: 'Volver a guardar',
  },
  opcional: {
    circulo: 'bg-white text-slate-500 border-slate-300',
    etiqueta: 'bg-slate-100 text-slate-600',
    texto: 'Si aplica',
  },
  bloqueado: {
    circulo: 'bg-slate-100 text-slate-400 border-slate-200',
    etiqueta: 'bg-slate-100 text-slate-500',
    texto: 'Espera',
  },
}

function Circulo({ paso, resaltar = false }) {
  const e = ESTILO[paso.estado]
  return (
    <span
      aria-hidden="true"
      className={`flex h-9 w-9 shrink-0 items-center justify-center rounded-full border-2 text-sm font-bold ${e.circulo} ${
        resaltar ? 'ring-4 ring-amber-200' : ''
      }`}
    >
      {paso.estado === 'hecho' ? '✓' : paso.numero}
    </span>
  )
}

/** Resumen arriba de la página: todos los pasos con su estado y un enlace a cada uno. */
export function ResumenPasos({ pasos }) {
  const obligatorios = pasos.filter((p) => p.estado !== 'opcional')
  const listos = obligatorios.filter((p) => p.estado === 'hecho').length
  const actual = pasoActual(pasos)
  return (
    <nav aria-label="Pasos de la liquidación" className="card mb-6">
      <p className="text-sm text-slate-700 mb-3">
        <strong>
          {listos} de {obligatorios.length}
        </strong>{' '}
        pasos obligatorios listos
        {actual ? (
          <>
            {' '}
            · sigue con el <strong>paso {actual}</strong>
          </>
        ) : listos === obligatorios.length ? (
          ' · liquidación completa ✅'
        ) : null}
      </p>
      <div
        className="h-2 w-full rounded-full bg-slate-100 mb-4"
        role="progressbar"
        aria-label="Avance de la liquidación"
        aria-valuemin={0}
        aria-valuemax={obligatorios.length}
        aria-valuenow={listos}
      >
        <div
          className="h-2 rounded-full bg-emerald-500 transition-all"
          style={{ width: `${(listos / Math.max(obligatorios.length, 1)) * 100}%` }}
        />
      </div>
      <ol className="grid gap-2 sm:grid-cols-2 lg:grid-cols-3">
        {pasos.map((p) => (
          <li key={p.numero}>
            <a
              href={`#paso-${p.numero}`}
              aria-current={p.numero === actual ? 'step' : undefined}
              className={`flex items-center gap-3 rounded-lg border p-2 min-h-11 hover:bg-slate-50 ${
                p.numero === actual ? 'border-amber-400 bg-amber-50' : 'border-slate-200'
              }`}
            >
              <Circulo paso={p} />
              <span className="min-w-0">
                <span className="block text-sm font-medium text-slate-800">
                  {p.emoji} {p.titulo}
                </span>
                <span className="block text-xs text-slate-500">{ESTILO[p.estado].texto}</span>
              </span>
            </a>
          </li>
        ))}
      </ol>
    </nav>
  )
}

/**
 * Un paso de la liquidación: número, título, qué hacer y su bloque. El título propio del bloque se
 * oculta a la vista (sigue para lectores de pantalla) para no repetirlo.
 */
export function Paso({ paso, actual, children }) {
  const e = ESTILO[paso.estado]
  return (
    <section
      id={`paso-${paso.numero}`}
      aria-labelledby={`paso-${paso.numero}-titulo`}
      className="relative mt-8 scroll-mt-20 border-l-2 border-slate-200 pl-6 ml-4 first:mt-0"
    >
      <div className="absolute -left-[19px] top-0">
        <Circulo paso={paso} resaltar={actual} />
      </div>
      <header className="mb-3 min-h-9">
        <div className="flex flex-wrap items-center gap-2">
          <h2 id={`paso-${paso.numero}-titulo`} className="text-lg font-bold text-slate-800">
            <span className="text-slate-500 font-semibold">Paso {paso.numero} ·</span> {paso.emoji}{' '}
            {paso.titulo}
          </h2>
          <span className={`rounded-full px-2 py-0.5 text-xs font-semibold ${e.etiqueta}`}>
            {e.texto}
          </span>
          {actual && (
            <span className="rounded-full bg-amber-500 px-2 py-0.5 text-xs font-semibold text-white">
              Sigue este
            </span>
          )}
        </div>
        <p className="text-sm text-slate-600 mt-1">{paso.ayuda}</p>
      </header>
      <div className="[&_section]:mt-0 [&_section>h2]:sr-only">{children}</div>
    </section>
  )
}
