import api from './axios'

export const obtenerHojaLiquidacion = (fecha) =>
  api.get('/hoja-liquidacion', { params: { fecha } }).then((r) => r.data)

/** Días con hoja guardada, del más reciente al más antiguo. */
export const fechasHojaLiquidacion = () => api.get('/hoja-liquidacion/fechas').then((r) => r.data)

/** data = { menudaContada, reguero } en pesos */
export const guardarHojaLiquidacion = (fecha, data) =>
  api.put('/hoja-liquidacion', data, { params: { fecha } }).then((r) => r.data)
