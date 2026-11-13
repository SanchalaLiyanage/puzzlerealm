import { Navigate, Outlet, useLocation } from 'react-router-dom'
import { LoadingSpinner } from '../../../components/ui/LoadingSpinner'
import { useAuth } from '../hooks/useAuth'
import type { AuthUser } from '../types'

interface ProtectedRouteProps {
  /** When set, the signed-in player must hold one of these roles (authorization). */
  roles?: AuthUser['role'][]
}

/**
 * Authentication gate: renders nested routes only for a verified session.
 * Visitors are sent to /login and returned to the page they asked for afterwards.
 */
export function ProtectedRoute({ roles }: ProtectedRouteProps) {
  const { data: user, isPending } = useAuth()
  const location = useLocation()

  if (isPending) {
    return (
      <div
        className="grid min-h-screen place-items-center bg-realm-950"
        role="status"
        aria-label="Checking your session"
      >
        <LoadingSpinner />
      </div>
    )
  }

  if (!user)
    return <Navigate to="/login" replace state={{ from: location.pathname + location.search }} />
  if (roles && !roles.includes(user.role)) return <Navigate to="/dashboard" replace />

  return <Outlet />
}
