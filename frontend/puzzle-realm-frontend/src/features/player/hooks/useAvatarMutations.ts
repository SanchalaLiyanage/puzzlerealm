import { useMutation, useQueryClient } from '@tanstack/react-query'
import { playerApi, type PlayerIdentity } from '../api/playerApi'
import { playerQueryKey } from './usePlayerProfile'

/** Both mutations return the refreshed identity, so the cache is replaced directly and every avatar on screen updates at once. */
function useAvatarMutation<TVariables>(
  mutationFn: (variables: TVariables) => Promise<PlayerIdentity>,
) {
  const client = useQueryClient()
  return useMutation({
    mutationFn,
    onSuccess: (identity) => client.setQueryData(playerQueryKey, identity),
  })
}

export const useUploadAvatar = () => useAvatarMutation((file: Blob) => playerApi.uploadAvatar(file))
export const useRemoveAvatar = () => useAvatarMutation(() => playerApi.removeAvatar())
