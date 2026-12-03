import api from './axios'

export const obtenerBancoDia = (fecha) =>
  api.get('/banco', { params: { fecha } }).then((r) => r.data)

/** data = { saldoInicial } (solo la primera hoja de banco) o {} */
export const guardarBancoDia = (fecha, data) =>
  api.put('/banco', data, { params: { fecha } }).then((r) => r.data)
