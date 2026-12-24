import api from './axios'

/** Monedas que entraron a la menuda o salieron de ella en esa jornada. */
export const monedasPorFecha = (fecha) =>
  api.get('/menuda', { params: { fecha } }).then((r) => r.data)

/**
 * data = { tipo: 'ENTRA'|'SALE', lugar: 'MENUDA_CONTADA'|'REGUERO'|'MENUDA_ESTIMADA', monto, nota? }
 */
export const anotarMonedas = (fecha, data) =>
  api.post('/menuda', data, { params: { fecha } }).then((r) => r.data)

export const eliminarMonedas = (id) => api.delete(`/menuda/${id}`)
