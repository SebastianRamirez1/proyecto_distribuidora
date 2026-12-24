import api from './axios'

/** Huevo dañado o repuesto de esa jornada; sin fecha, el de la jornada abierta. */
export const mermasPorFecha = (fecha) =>
  api.get('/mermas', { params: { fecha } }).then((r) => r.data)

/**
 * data = { motivo: 'ROTO'|'PODRIDO'|'CAMBIO_CLIENTE'|'OTRO'|'REPUESTO', tipoProducto, cantidad,
 * ubicacionId?, nota? }. Sin ubicacionId: la bodega principal.
 */
export const anotarMerma = (fecha, data) =>
  api.post('/mermas', data, { params: { fecha } }).then((r) => r.data)

export const anularMerma = (id) => api.delete(`/mermas/${id}`)
