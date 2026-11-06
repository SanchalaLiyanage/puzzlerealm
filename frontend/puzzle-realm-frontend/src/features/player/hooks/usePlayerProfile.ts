import { useQuery } from '@tanstack/react-query'
import { useAuth } from '../../auth/hooks/useAuth'
import { playerApi } from '../api/playerApi'

export const playerQueryKey = ['player', 'me'] as const

/** The signed-in player's identity (level, XP, avatar). Disabled while signed out. */
export function usePlayerProfile() {
  const { data: user } = useAuth()
  return useQuery({
    queryKey: playerQueryKey,
    queryFn: playerApi.me,
    enabled: Boolean(user),
    staleTime: 30_000,
  })
}
