import { Navigate, useLocation } from 'react-router-dom'
import { useAuth } from './useAuth.js'

export default function RequireAuth({ role, children }) {
  const { auth } = useAuth()
  const location = useLocation()

  if (!auth) {
    return <Navigate to="/login" replace state={{ from: location.pathname }} />
  }
  if (role && auth.role !== role) {
    return <Navigate to="/" replace />
  }
  return children
}
