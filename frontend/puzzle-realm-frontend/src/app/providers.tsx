import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { useEffect, type PropsWithChildren } from 'react'
import { onSessionExpired } from '../api/httpClient'
import { authQueryKey } from '../features/auth/hooks/useAuth'

const queryClient = new QueryClient({
  defaultOptions: {
    queries: { retry: false, refetchOnWindowFocus: false },
  },
})

/** When the server rejects an established session, mark the player signed out so guards redirect to /login. */
function SessionWatcher() {
  useEffect(
    () =>
      onSessionExpired(() => {
        queryClient.removeQueries({ predicate: (query) => query.queryKey[0] !== authQueryKey[0] })
        queryClient.setQueryData(authQueryKey, null)
      }),
    [],
  )
  return null
}

export function AppProviders({ children }: PropsWithChildren) {
  return (
    <QueryClientProvider client={queryClient}>
      <SessionWatcher />
      {children}
    </QueryClientProvider>
  )
}
