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

/** Cargas y devoluciones del carro de la ruta en esa jornada, con el resumen por tipo. */
export const obtenerCarroRuta = (fecha) =>
  api.get('/ruta/carro', { params: { fecha } }).then((r) => r.data)

/** data = { tipo: 'CARGA'|'DEVOLUCION', tipoProducto, cantidad, ubicacionId? (sin = bodega principal) } */
export const registrarEnCarroRuta = (fecha, data) =>
  api.post('/ruta/carro', data, { params: { fecha } }).then((r) => r.data)

export const anularDelCarroRuta = (movimientoId) =>
  api.delete(`/ruta/carro/${movimientoId}`).then((r) => r.data)
