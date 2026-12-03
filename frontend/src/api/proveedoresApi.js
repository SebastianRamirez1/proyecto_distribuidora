import api from './axios'

export const listarProveedores = () => api.get('/proveedores').then((r) => r.data)

/** data = { nombre, notas?, saldoInicial? } */
export const crearProveedor = (data) => api.post('/proveedores', data).then((r) => r.data)

export const actualizarProveedor = (id, data) =>
  api.put(`/proveedores/${id}`, data).then((r) => r.data)

export const cambiarEstadoProveedor = (id, activo) =>
  api.post(`/proveedores/${id}/${activo ? 'activar' : 'desactivar'}`).then((r) => r.data)

export const movimientosProveedor = (id) =>
  api.get(`/proveedores/${id}/movimientos`).then((r) => r.data)

/** data = { monto, descripcion? } */
export const registrarCargoProveedor = (id, data) =>
  api.post(`/proveedores/${id}/cargos`, data).then((r) => r.data)

/** data = { monto, desdeBanco, descripcion? } */
export const registrarPagoProveedor = (id, data) =>
  api.post(`/proveedores/${id}/pagos`, data).then((r) => r.data)

export const anularMovimientoProveedor = (movimientoId) =>
  api.delete(`/proveedores/movimientos/${movimientoId}`)
