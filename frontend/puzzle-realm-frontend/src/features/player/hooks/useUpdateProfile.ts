import { useMutation, useQueryClient } from '@tanstack/react-query'
import { authQueryKey } from '../../auth/hooks/useAuth'
import { playerApi } from '../api/playerApi'
import { playerQueryKey } from './usePlayerProfile'

/** The display name is shown in the header, leaderboard and greetings, so every cached copy is refreshed. */
export function useUpdateProfile() {
  const client = useQueryClient()
  return useMutation({
    mutationFn: (request: { displayName: string; avatarKey: string }) =>
      playerApi.updateProfile(request),
    onSuccess: async () => {
      await Promise.all([
        client.invalidateQueries({ queryKey: playerQueryKey }),
        client.invalidateQueries({ queryKey: authQueryKey }),
        client.invalidateQueries({ queryKey: ['leaderboard'] }),
      ])
    },
  })
}
