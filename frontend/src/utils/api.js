import { getToken } from './auth'

const BASE = ''

function authHeaders() {
  const token = getToken()
  return token ? { Authorization: `Bearer ${token}` } : {}
}

export async function apiGet(path, params = {}) {
  const query = new URLSearchParams()
  Object.entries(params).forEach(([k, v]) => {
    if (v !== undefined && v !== null && v !== '') query.append(k, v)
  })
  const qs = query.toString()
  const url = `${BASE}${path}${qs ? '?' + qs : ''}`
  const res = await fetch(url, { headers: authHeaders() })
  const data = await res.json()
  if (!res.ok) throw new Error(data.message || '请求失败')
  return data
}

export async function apiPost(path, body = {}) {
  const res = await fetch(`${BASE}${path}`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', ...authHeaders() },
    body: JSON.stringify(body)
  })
  const data = await res.json()
  if (!res.ok) throw new Error(data.message || '请求失败')
  return data
}

export function buildSseUrl(path, params) {
  const query = new URLSearchParams()
  Object.entries(params).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== '') {
      query.append(key, value)
    }
  })
  return `${BASE}${path}?${query.toString()}`
}

export function createSessionId(prefix = 'chat') {
  return `${prefix}_${Date.now()}_${Math.floor(Math.random() * 1000)}`
}

export function createAuthEventSource(path, params) {
  const token = getToken()
  const url = buildSseUrl(path, params)
  if (token) {
    return new EventSource(`${url}&token=${encodeURIComponent(token)}`)
  }
  return new EventSource(url)
}

export const stringifyContent = (value) => {
  if (value == null) return ''
  if (typeof value === 'string') return value
  if (Array.isArray(value)) return value.map((item) => stringifyContent(item)).filter(Boolean).join('\n')
  if (typeof value === 'object') {
    const preferredKeys = ['result', 'content', 'message', 'answer', 'output', 'text']
    for (const key of preferredKeys) {
      if (value[key]) return stringifyContent(value[key])
    }
    try { return JSON.stringify(value, null, 2) } catch { return String(value) }
  }
  return String(value)
}

export const normalizeApiResponse = (payload) => {
  if (typeof payload === 'string') return { success: true, message: '请求成功', content: payload, raw: payload }
  if (!payload || typeof payload !== 'object') return { success: false, message: '返回数据格式无法识别', content: '', raw: payload }
  if ('code' in payload) {
    const success = payload.code === 0
    return { success, message: payload.message || (success ? '请求成功' : '请求失败'), content: stringifyContent(payload.data), raw: payload }
  }
  if ('status' in payload) {
    const success = payload.status === 'success'
    return { success, message: payload.message || (success ? '请求成功' : '请求失败'), content: stringifyContent(payload.result ?? payload.data), raw: payload }
  }
  return { success: true, message: '请求成功', content: stringifyContent(payload), raw: payload }
}
