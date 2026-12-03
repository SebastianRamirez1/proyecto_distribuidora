import api from './axios'

export const listarUbicaciones = () => api.get('/ubicaciones').then((r) => r.data)

export const crearUbicacion = (nombre) => api.post('/ubicaciones', { nombre }).then((r) => r.data)

export const renombrarUbicacion = (id, nombre) =>
  api.put(`/ubicaciones/${id}`, { nombre }).then((r) => r.data)

export const cambiarEstadoUbicacion = (id, activa) =>
  api.post(`/ubicaciones/${id}/${activa ? 'activar' : 'desactivar'}`).then((r) => r.data)

export const movimientosUbicacion = (id) =>
  api.get(`/ubicaciones/${id}/movimientos`).then((r) => r.data)

/** data = { tipo: 'ENTRADA'|'SALIDA', tipoProducto, cantidad, conBodega, descripcion? } */
export const registrarMovimientoUbicacion = (id, data) =>
  api.post(`/ubicaciones/${id}/movimientos`, data).then((r) => r.data)

export const anularMovimientoUbicacion = (movimientoId) =>
  api.delete(`/ubicaciones/movimientos/${movimientoId}`)
