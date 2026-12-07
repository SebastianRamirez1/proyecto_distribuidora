import api from './axios'

export const retirosPorFecha = (fecha) =>
  api.get('/retiros', { params: { fecha } }).then((r) => r.data)

/** data = { origen: 'EFECTIVO'|'BANCO', concepto, monto } */
export const registrarRetiro = (fecha, data) =>
  api.post('/retiros', data, { params: { fecha } }).then((r) => r.data)

export const eliminarRetiro = (id) => api.delete(`/retiros/${id}`)
