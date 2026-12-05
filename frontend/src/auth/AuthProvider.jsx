import { useCallback, useEffect, useMemo, useState } from 'react'
import { AuthContext } from './AuthContext.js'
import { api, getStoredAuth, storeAuth } from '../lib/api.js'

export default function AuthProvider({ children }) {
  const [auth, setAuth] = useState(() => getStoredAuth())

  useEffect(() => {
    const onLogout = () => setAuth(null)
    window.addEventListener('smartcrop:logout', onLogout)
    return () => window.removeEventListener('smartcrop:logout', onLogout)
  }, [])

  const save = useCallback((data) => {
    storeAuth(data)
    setAuth(data)
    return data
  }, [])

  const login = useCallback(
    async (email, password) => save(await api('/api/auth/login', { method: 'POST', body: { email, password } })),
    [save],
  )

  const register = useCallback(
    async (name, email, password) =>
      save(await api('/api/auth/register', { method: 'POST', body: { name, email, password } })),
    [save],
  )

  const logout = useCallback(() => {
    storeAuth(null)
    sessionStorage.removeItem('smartcrop_last')
    setAuth(null)
  }, [])

  const value = useMemo(() => ({ auth, login, register, logout }), [auth, login, register, logout])
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}
