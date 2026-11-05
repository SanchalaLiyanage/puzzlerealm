import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { isAxiosError } from 'axios'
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
    throwOnError: (error) => !isAxiosError(error),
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

/** The backend's register endpoint creates the account only, so we sign in straight after. */
export function useRegister() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: async ({ email, username, password }: RegisterRequest) => {
      await authApi.register({ email, username, password })
      return authApi.login({ identifier: username, password })
    },
    onSuccess: (user: AuthUser) => {
      queryClient.clear()
      queryClient.setQueryData(authQueryKey, user)
    },
  })
}

export function useLogout() {
  const reset = useResetSession()
  return useMutation({
    mutationFn: authApi.logout,
    onSettled: reset,
  })
}
