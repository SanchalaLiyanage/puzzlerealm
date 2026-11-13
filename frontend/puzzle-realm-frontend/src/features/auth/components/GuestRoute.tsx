import { Navigate, Outlet, useLocation } from 'react-router-dom'
import { LoadingSpinner } from '../../../components/ui/LoadingSpinner'
import { useAuth } from '../hooks/useAuth'
import { resolvePostAuthPath } from '../utils/redirect'

/** Login/signup are for visitors only; a signed-in player is sent straight to the dashboard. */
export function GuestRoute() {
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

  // Honour the originally requested page so a successful sign-in lands where the player was heading.
  return user ? <Navigate to={resolvePostAuthPath(location.state)} replace /> : <Outlet />
}
