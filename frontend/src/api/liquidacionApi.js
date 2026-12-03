import api from './axios'

export const obtenerLiquidacionInventario = (fecha) =>
  api.get('/liquidacion/inventario', { params: { fecha } }).then((r) => r.data)

/** data = { lineas: [{ tipo, contado, precioBase }], excepciones: [{ tipo, cantidad, precio }] } */
export const guardarLiquidacionInventario = (fecha, data) =>
  api.put('/liquidacion/inventario', data, { params: { fecha } }).then((r) => r.data)
