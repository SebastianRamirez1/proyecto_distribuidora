/**
 * Pasos de la liquidación en el orden en que se hacen. El estado de los obligatorios sale de la
 * hoja de liquidación: sus `pendientes` dicen qué bloques faltan por guardar.
 */
export const armarPasos = (hoja) => {
  const falta = (concepto) => !hoja || hoja.pendientes.includes(concepto)
  const obligatorio = (concepto) => {
    if (falta(concepto)) return 'pendiente'
    return hoja.revisar?.includes(concepto) ? 'revisar' : 'hecho'
  }
  let estadoHoja = 'pendiente'
  if (hoja && hoja.pendientes.length > 0) estadoHoja = 'bloqueado'
  else if (hoja?.guardada) estadoHoja = hoja.desactualizada ? 'revisar' : 'hecho'
  return [
    {
      numero: 1,
      emoji: '🚚',
      titulo: 'Carro de la ruta',
      estado: 'opcional',
      ayuda:
        'Si salió la ruta: el sobrante que volvió y lo que se carga para mañana. Va antes del inventario porque mueve el huevo de la bodega.',
    },
    {
      numero: 2,
      emoji: '🥚',
      titulo: 'Inventario',
      estado: obligatorio('INVENTARIO'),
      ayuda:
        'Cuenta el huevo de la bodega, compáralo con el sistema y guarda la liquidación. Si falta porque se dañó, anótalo abajo antes de guardar.',
    },
    {
      numero: 3,
      emoji: '🛵',
      titulo: 'Cierre de la ruta',
      estado: obligatorio('FIADOS_RUTA'),
      ayuda: 'Pasa los fiados de los cuadernos de la ruta y lo que entrega en dinero.',
    },
    {
      numero: 4,
      emoji: '💸',
      titulo: 'Retiros, pagos y monedas',
      estado: 'opcional',
      ayuda:
        'Si el dueño sacó plata del efectivo o del banco, o si te pagaron con monedas, anótalo aquí antes de guardar el banco.',
    },
    {
      numero: 5,
      emoji: '🏦',
      titulo: 'Banco',
      estado: obligatorio('BANCO'),
      ayuda:
        'Revisa lo que entra y sale del banco hoy y guárdalo. Hazlo después de la ruta, los retiros y las monedas.',
    },
    {
      numero: 6,
      emoji: '📒',
      titulo: 'Hoja de liquidación',
      estado: estadoHoja,
      ayuda:
        estadoHoja === 'bloqueado'
          ? 'Se habilita cuando estén guardados el inventario, el cierre de la ruta y el banco.'
          : 'Escribe la menuda contada (C) y los regueros (R), revisa que cuadre y guarda.',
    },
  ]
}

/** El primer paso obligatorio sin terminar es el que toca ahora. */
export const pasoActual = (pasos) =>
  pasos.find((p) => p.estado === 'pendiente' || p.estado === 'revisar')?.numero ?? null
