const API_URL = import.meta.env.VITE_API_URL || 'http://localhost:8080'
const STORAGE_KEY = 'smartcrop_auth'

export class ApiError extends Error {
  constructor(message, status) {
    super(message)
    this.status = status
  }
}

export function getStoredAuth() {
  try {
    return JSON.parse(localStorage.getItem(STORAGE_KEY))
  } catch {
    return null
  }
}

export function storeAuth(auth) {
  if (auth) {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(auth))
  } else {
    localStorage.removeItem(STORAGE_KEY)
  }
}

function friendlyMessage(status, data) {
  const msg = data?.message
  if (msg && !msg.startsWith('Validation failed')) {
    return msg
  }
  if (status === 400) return 'Some details are not valid. Please check the form.'
  if (status === 401) return 'Please log in again.'
  if (status === 403) return 'You do not have access to this page.'
  return `Something went wrong (error ${status}). Please try again.`
}

export async function api(path, { method = 'GET', body } = {}) {
  const auth = getStoredAuth()
  const headers = {}
  if (body !== undefined) headers['Content-Type'] = 'application/json'
  if (auth?.token) headers.Authorization = `Bearer ${auth.token}`

  let res
  try {
    res = await fetch(API_URL + path, {
      method,
      headers,
      body: body !== undefined ? JSON.stringify(body) : undefined,
    })
  } catch {
    throw new ApiError('Cannot reach the SmartCrop server. Is the backend running?', 0)
  }

  const text = await res.text()
  let data = null
  if (text) {
    try {
      data = JSON.parse(text)
    } catch {
      data = null
    }
  }

  if (!res.ok) {
    if (res.status === 401 && auth?.token && !path.startsWith('/api/auth/')) {
      storeAuth(null)
      window.dispatchEvent(new Event('smartcrop:logout'))
    }
    throw new ApiError(friendlyMessage(res.status, data), res.status)
  }
  return data
}
