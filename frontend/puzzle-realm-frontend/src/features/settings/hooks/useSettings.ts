import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useAuth } from '../../auth/hooks/useAuth'
import { settingsApi } from '../api/settingsApi'
import type { ChangePasswordRequest, Preferences } from '../types'

export const settingsQueryKey = ['settings'] as const

/** The signed-in player's saved preferences. Disabled while signed out so public pages never call the API. */
export function useSettings() {
  const { data: user } = useAuth()
  return useQuery({
    queryKey: settingsQueryKey,
    queryFn: settingsApi.get,
    enabled: Boolean(user),
    staleTime: 5 * 60_000,
  })
}

/** The server returns the saved document, so the cache is replaced directly with no extra round trip. */
export function useSavePreferences() {
  const client = useQueryClient()
  return useMutation({
    mutationFn: (preferences: Preferences) => settingsApi.save(preferences),
    onSuccess: (saved) => {
      client.setQueryData(settingsQueryKey, saved)
      // Leaderboard visibility is a preference, so a cached board may now be out of date.
      void client.invalidateQueries({ queryKey: ['leaderboard'] })
    },
  })
}

export function useResetPreferences() {
  const client = useQueryClient()
  return useMutation({
    mutationFn: () => settingsApi.reset(),
    onSuccess: (saved) => {
      client.setQueryData(settingsQueryKey, saved)
      void client.invalidateQueries({ queryKey: ['leaderboard'] })
    },
  })
}

export function useChangePassword() {
  return useMutation({
    mutationFn: (request: ChangePasswordRequest) => settingsApi.changePassword(request),
  })
}
