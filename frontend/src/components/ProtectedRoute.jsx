import { Navigate } from 'react-router-dom'
import { useAuth } from '../contexts/AuthContext'

/**
 * Guards a route by authentication and, optionally, role. This is a UX
 * convenience only -- the backend's @PreAuthorize annotations (see
 * SecurityConfig.java and each controller) are the actual enforcement
 * boundary. Someone could bypass this component entirely and the API
 * would still correctly reject an unauthorized request.
 */
export default function ProtectedRoute({ children, allowedRoles }) {
  const { user } = useAuth()

  if (!user) {
    return <Navigate to="/login" replace />
  }

  if (allowedRoles && !allowedRoles.includes(user.role)) {
    return <Navigate to="/" replace />
  }

  return children
}
