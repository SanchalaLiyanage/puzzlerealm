import { useAuth } from '../../features/auth/hooks/useAuth'
import { LoadingSpinner } from '../ui/LoadingSpinner'
import { AppLayout } from './AppLayout'
import { PageLayout } from './PageLayout'

/**
 * Shared pages (leaderboard, events, ...) render inside the signed-in shell
 * for players and inside the public site shell for visitors.
 */
export function AdaptiveLayout() {
  const { data: user, isLoading } = useAuth()

  if (isLoading) {
    return (
      <div className="grid min-h-screen place-items-center bg-realm-950 text-gold-400">
        <LoadingSpinner />
      </div>
    )
  }
  return user ? <AppLayout /> : <PageLayout />
}
