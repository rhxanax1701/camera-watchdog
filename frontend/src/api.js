import axios from 'axios'

const api = axios.create({ baseURL: 'http://10.0.0.10:8082/api' })

let token = null
export function setToken(t) { token = t; api.defaults.headers.common['Authorization'] = `Bearer ${t}` }

export async function login(username, password) {
  const { data } = await api.post('/auth/login', { username, password })
  setToken(data.token)
  return data.token
}

export async function getEvents() {
  const { data } = await api.get('/events')
  return data
}

export default api