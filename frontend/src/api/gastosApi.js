import api from './axios'

export const gastosPorFecha = (fecha) =>
  api.get('/gastos', { params: { fecha } }).then((r) => r.data)

/** data = { concepto, monto, jornadaId? } — sin jornadaId se usa la jornada abierta */
export const registrarGasto = (data) => api.post('/gastos', data).then((r) => r.data)

export const eliminarGasto = (id) => api.delete(`/gastos/${id}`)
