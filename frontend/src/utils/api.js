export const createSessionId = (prefix = 'chat') =>
  `${prefix}_${Date.now()}_${Math.floor(Math.random() * 1000)}`

export const stringifyContent = (value) => {
  if (value == null) {
    return ''
  }

  if (typeof value === 'string') {
    return value
  }

  if (Array.isArray(value)) {
    return value.map((item) => stringifyContent(item)).filter(Boolean).join('\n')
  }

  if (typeof value === 'object') {
    const preferredKeys = ['result', 'content', 'message', 'answer', 'output', 'text']

    for (const key of preferredKeys) {
      if (value[key]) {
        return stringifyContent(value[key])
      }
    }

    try {
      return JSON.stringify(value, null, 2)
    } catch {
      return String(value)
    }
  }

  return String(value)
}

export const normalizeApiResponse = (payload) => {
  if (typeof payload === 'string') {
    return {
      success: true,
      message: '请求成功',
      content: payload,
      raw: payload
    }
  }

  if (!payload || typeof payload !== 'object') {
    return {
      success: false,
      message: '返回数据格式无法识别',
      content: '',
      raw: payload
    }
  }

  if ('code' in payload) {
    const success = payload.code === 0
    const content = stringifyContent(payload.data)

    return {
      success,
      message: payload.message || (success ? '请求成功' : '请求失败'),
      content,
      raw: payload
    }
  }

  if ('status' in payload) {
    const success = payload.status === 'success'
    const content = stringifyContent(payload.result ?? payload.data)

    return {
      success,
      message: payload.message || (success ? '请求成功' : '请求失败'),
      content,
      raw: payload
    }
  }

  return {
    success: true,
    message: '请求成功',
    content: stringifyContent(payload),
    raw: payload
  }
}

export const buildSseUrl = (path, params) => {
  const query = new URLSearchParams()

  Object.entries(params).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== '') {
      query.append(key, value)
    }
  })

  return `${path}?${query.toString()}`
}
