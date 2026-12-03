import api from './axios'

export const obtenerBarriosRuta = () => api.get('/ruta/barrios').then((r) => r.data)

export const crearBarrioRuta = (nombre) => api.post('/ruta/barrios', { nombre }).then((r) => r.data)

export const cambiarEstadoBarrioRuta = (id, activo) =>
  api.post(`/ruta/barrios/${id}/${activo ? 'activar' : 'desactivar'}`).then((r) => r.data)

export const obtenerCierreRuta = (fecha) =>
  api.get('/ruta/cierre', { params: { fecha } }).then((r) => r.data)

/** data = { fiados: [{ barrioId, total }], efectivo, transferencias, reguero } */
export const guardarCierreRuta = (fecha, data) =>
  api.put('/ruta/cierre', data, { params: { fecha } }).then((r) => r.data)
