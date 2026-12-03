import api from './axios'

export const listarMayoristas = () => api.get('/mayoristas').then((r) => r.data)

/** data = { nombre, notas?, saldoInicial? } */
export const crearMayorista = (data) => api.post('/mayoristas', data).then((r) => r.data)

export const actualizarMayorista = (id, data) =>
  api.put(`/mayoristas/${id}`, data).then((r) => r.data)

export const cambiarEstadoMayorista = (id, activo) =>
  api.post(`/mayoristas/${id}/${activo ? 'activar' : 'desactivar'}`).then((r) => r.data)

export const movimientosMayorista = (id) =>
  api.get(`/mayoristas/${id}/movimientos`).then((r) => r.data)

/** data = { tipoProducto, cantidad, precioUnitario } */
export const registrarVentaMayorista = (id, data) =>
  api.post(`/mayoristas/${id}/ventas`, data).then((r) => r.data)

/** data = { monto, medioPago, descripcion? } */
export const registrarAbonoMayorista = (id, data) =>
  api.post(`/mayoristas/${id}/abonos`, data).then((r) => r.data)

export const anularMovimientoMayorista = (movimientoId) =>
  api.delete(`/mayoristas/movimientos/${movimientoId}`)
