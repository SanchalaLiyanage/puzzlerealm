import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { isHttpError } from '../../../api/httpClient'
import { authApi } from '../api/authApi'
import type { AuthUser, LoginRequest, RegisterRequest } from '../types'

export const authQueryKey = ['auth', 'me'] as const

/**
 * Current player session. A 401 or an unreachable server both resolve to
 * "signed out" so public pages keep rendering; only programming errors throw.
 */
export function useAuth() {
  return useQuery({
    queryKey: authQueryKey,
    queryFn: authApi.me,
    retry: false,
    staleTime: 60_000,
    throwOnError: (error) => !isHttpError(error),
  })
}

/** Which social sign-in buttons the server can actually serve. Static for the life of a deployment. */
export function useSocialProviders() {
  return useQuery({
    queryKey: ['auth', 'providers'],
    queryFn: authApi.providers,
    staleTime: Infinity,
    retry: false,
  })
}

/** Drops every cached query so one player's data can never leak into the next session. */
function useResetSession() {
  const queryClient = useQueryClient()
  return () => {
    queryClient.clear()
    queryClient.setQueryData(authQueryKey, null)
  }
}

export function useLogin() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (request: LoginRequest) => authApi.login(request),
    onSuccess: (user: AuthUser) => {
      queryClient.clear()
      queryClient.setQueryData(authQueryKey, user)
    },
  })
}

/** Registration creates an account only; the player signs in separately afterwards. */
export function useRegister() {
  return useMutation({
    mutationFn: (request: RegisterRequest) => authApi.register(request),
  })
}

export function useLogout() {
  const reset = useResetSession()
  return useMutation({
    mutationFn: authApi.logout,
    onSettled: reset,
  })
}
