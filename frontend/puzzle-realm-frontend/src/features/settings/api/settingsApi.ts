import { httpClient } from '../../../api/httpClient'
import type { ChangePasswordRequest, PlayerSettings, Preferences } from '../types'

export const settingsApi = {
  /** The player comes from the session cookie, never from a parameter. Defaults until the first save. */
  get: async () => (await httpClient.get<PlayerSettings>('/api/v1/settings')).data,
  /** Full replacement: the client always holds the whole document. */
  save: async (preferences: Preferences) =>
    (await httpClient.put<PlayerSettings>('/api/v1/settings', preferences)).data,
  reset: async () => (await httpClient.delete<PlayerSettings>('/api/v1/settings')).data,
  /** 400 with code INCORRECT_PASSWORD when the current password is wrong. */
  changePassword: async (request: ChangePasswordRequest) => {
    await httpClient.post('/api/v1/settings/password', request)
  },
}
