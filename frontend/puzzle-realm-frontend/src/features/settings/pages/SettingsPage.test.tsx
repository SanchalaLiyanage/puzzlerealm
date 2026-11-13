import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { AxiosError, type AxiosResponse } from 'axios'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { renderRoute } from '../../../test/renderWithProviders'
import { playerApi } from '../../player/api/playerApi'
import { settingsApi } from '../api/settingsApi'
import type { PlayerSettings } from '../types'
import { SettingsPage } from './SettingsPage'

vi.mock('../api/settingsApi')
vi.mock('../../player/api/playerApi')
vi.mock('../../auth/hooks/useAuth', () => ({
  authQueryKey: ['auth', 'me'],
  useAuth: () => ({
    data: {
      userId: 'u1',
      username: 'sam',
      email: 'sam@example.com',
      playerId: 'p1',
      displayName: 'Sam',
      role: 'PLAYER',
    },
  }),
}))

const settings = (over: Partial<PlayerSettings> = {}): PlayerSettings => ({
  appearance: { textSize: 'MEDIUM', reducedMotion: false },
  gameplay: { preferredDifficulty: 'EASY' },
  notifications: { rewardAlerts: true, leaderboardAlerts: true, weeklyDigest: false },
  privacy: { showOnLeaderboard: true },
  updatedAt: null,
  ...over,
})

const httpError = (status: number, data: object = {}) =>
  new AxiosError('failed', String(status), undefined, undefined, { status, data } as AxiosResponse)

beforeEach(() => {
  vi.resetAllMocks()
  document.documentElement.removeAttribute('style')
  document.documentElement.removeAttribute('data-reduced-motion')
  vi.mocked(settingsApi.get).mockResolvedValue(settings())
  vi.mocked(playerApi.me).mockResolvedValue({
    playerId: 'p1',
    username: 'sam',
    displayName: 'Sam',
    avatarKey: 'default',
    level: 3,
    experiencePoints: 1200,
  })
})

const renderPage = async () => {
  renderRoute(<SettingsPage />)
  await screen.findByRole('region', { name: 'Appearance' })
}

describe('SettingsPage preferences', () => {
  it('shows every section with the saved values', async () => {
    vi.mocked(settingsApi.get).mockResolvedValue(
      settings({
        gameplay: { preferredDifficulty: 'HARD' },
        notifications: { rewardAlerts: false, leaderboardAlerts: true, weeklyDigest: true },
      }),
    )
    await renderPage()

    for (const name of [
      'Profile',
      'Appearance',
      'Gameplay',
      'Notifications',
      'Privacy',
      'Security',
      'Your data',
    ]) {
      expect(screen.getByRole('region', { name })).toBeInTheDocument()
    }
    expect(screen.getByRole('radio', { name: 'Hard' })).toBeChecked()
    expect(screen.getByRole('radio', { name: 'Default' })).toBeChecked()
    expect(screen.getByRole('switch', { name: 'Reward alerts' })).not.toBeChecked()
    expect(screen.getByRole('switch', { name: 'Weekly summary' })).toBeChecked()
    expect(screen.getByRole('switch', { name: 'Show me on leaderboards' })).toBeChecked()
    expect(screen.queryByRole('region', { name: /unsaved changes/i })).not.toBeInTheDocument()
  })

  it('collects edits into one save of the whole document', async () => {
    const user = userEvent.setup()
    const saved = settings({
      gameplay: { preferredDifficulty: 'MEDIUM' },
      privacy: { showOnLeaderboard: false },
      updatedAt: '2026-06-10T12:00:00Z',
    })
    vi.mocked(settingsApi.save).mockResolvedValue(saved)
    await renderPage()

    await user.click(screen.getByRole('radio', { name: 'Medium' }))
    await user.click(screen.getByRole('switch', { name: 'Show me on leaderboards' }))
    const bar = screen.getByRole('region', { name: /unsaved changes/i })
    await user.click(within(bar).getByRole('button', { name: /save changes/i }))

    await waitFor(() => expect(settingsApi.save).toHaveBeenCalledTimes(1))
    expect(vi.mocked(settingsApi.save).mock.calls[0][0]).toEqual({
      appearance: { textSize: 'MEDIUM', reducedMotion: false },
      gameplay: { preferredDifficulty: 'MEDIUM' },
      notifications: { rewardAlerts: true, leaderboardAlerts: true, weeklyDigest: false },
      privacy: { showOnLeaderboard: false },
    })
    expect(await screen.findByText('Preferences saved.')).toBeInTheDocument()
    expect(screen.queryByRole('region', { name: /unsaved changes/i })).not.toBeInTheDocument()
    expect(screen.getByRole('switch', { name: 'Show me on leaderboards' })).not.toBeChecked()
  })

  it('discard drops the edits without calling the server', async () => {
    const user = userEvent.setup()
    await renderPage()
    await user.click(screen.getByRole('switch', { name: 'Weekly summary' }))
    expect(screen.getByRole('switch', { name: 'Weekly summary' })).toBeChecked()
    await user.click(screen.getByRole('button', { name: 'Discard' }))
    expect(screen.getByRole('switch', { name: 'Weekly summary' })).not.toBeChecked()
    expect(settingsApi.save).not.toHaveBeenCalled()
  })

  it('treats flipping a value back as no change', async () => {
    const user = userEvent.setup()
    await renderPage()
    await user.click(screen.getByRole('switch', { name: 'Reduce motion' }))
    expect(screen.getByRole('region', { name: /unsaved changes/i })).toBeInTheDocument()
    await user.click(screen.getByRole('switch', { name: 'Reduce motion' }))
    expect(screen.queryByRole('region', { name: /unsaved changes/i })).not.toBeInTheDocument()
  })

  it('previews appearance live and restores the saved look when the edit is discarded', async () => {
    const user = userEvent.setup()
    await renderPage()
    expect(document.documentElement.style.fontSize).toBe('14px')

    await user.click(screen.getByRole('radio', { name: 'Large' }))
    await user.click(screen.getByRole('switch', { name: 'Reduce motion' }))
    expect(document.documentElement.style.fontSize).toBe('16px')
    expect(document.documentElement).toHaveAttribute('data-reduced-motion', 'true')

    await user.click(screen.getByRole('button', { name: 'Discard' }))
    expect(document.documentElement.style.fontSize).toBe('14px')
    expect(document.documentElement).not.toHaveAttribute('data-reduced-motion')
  })

  it('restores defaults only after a confirmation', async () => {
    const user = userEvent.setup()
    vi.mocked(settingsApi.get).mockResolvedValue(
      settings({ gameplay: { preferredDifficulty: 'HARD' } }),
    )
    vi.mocked(settingsApi.reset).mockResolvedValue(settings({ updatedAt: '2026-06-10T12:00:00Z' }))
    await renderPage()

    await user.click(screen.getByRole('button', { name: /restore defaults/i }))
    expect(settingsApi.reset).not.toHaveBeenCalled()
    await user.click(screen.getByRole('button', { name: /yes, restore/i }))
    await waitFor(() => expect(settingsApi.reset).toHaveBeenCalled())
    expect(await screen.findByText(/restored to defaults/i)).toBeInTheDocument()
    expect(screen.getByRole('radio', { name: 'Easy' })).toBeChecked()
  })

  it('shows the server reason when saving fails and keeps the edits', async () => {
    const user = userEvent.setup()
    vi.mocked(settingsApi.save).mockRejectedValue(httpError(500))
    await renderPage()
    await user.click(screen.getByRole('switch', { name: 'Weekly summary' }))
    await user.click(screen.getByRole('button', { name: /save changes/i }))
    expect(await screen.findByRole('alert')).toHaveTextContent(/could not be completed/i)
    expect(screen.getByRole('switch', { name: 'Weekly summary' })).toBeChecked()
  })

  it('offers a retry when the preferences cannot be loaded', async () => {
    const user = userEvent.setup()
    vi.mocked(settingsApi.get).mockRejectedValueOnce(httpError(500))
    renderRoute(<SettingsPage />)
    expect(await screen.findByRole('alert')).toHaveTextContent(/could not be completed/i)
    await user.click(screen.getByRole('button', { name: /try again/i }))
    expect(await screen.findByRole('region', { name: 'Appearance' })).toBeInTheDocument()
  })
})

describe('SettingsPage profile', () => {
  it('saves a new display name and avatar for the signed-in player', async () => {
    const user = userEvent.setup()
    vi.mocked(playerApi.updateProfile).mockResolvedValue({
      playerId: 'p1',
      username: 'sam',
      displayName: 'Captain Sam',
      avatarKey: 'ocean',
      level: 3,
      experiencePoints: 1200,
    })
    await renderPage()
    const profile = screen.getByRole('region', { name: 'Profile' })
    const save = within(profile).getByRole('button', { name: /save profile/i })
    expect(save).toBeDisabled()

    const name = within(profile).getByLabelText('Display name')
    await user.clear(name)
    await user.type(name, '  Captain Sam ')
    await user.click(within(profile).getByRole('radio', { name: /ocean/i }))
    await user.click(save)

    await waitFor(() =>
      expect(playerApi.updateProfile).toHaveBeenCalledWith({
        displayName: 'Captain Sam',
        avatarKey: 'ocean',
      }),
    )
    expect(await within(profile).findByText('Profile updated.')).toBeInTheDocument()
  })

  it('blocks a display name that is too short', async () => {
    const user = userEvent.setup()
    await renderPage()
    const profile = screen.getByRole('region', { name: 'Profile' })
    const name = within(profile).getByLabelText('Display name')
    await user.clear(name)
    await user.type(name, 'ab')
    expect(within(profile).getByText(/at least 3 characters/i)).toBeInTheDocument()
    expect(within(profile).getByRole('button', { name: /save profile/i })).toBeDisabled()
  })
})

describe('SettingsPage security', () => {
  const fill = async (
    user: ReturnType<typeof userEvent.setup>,
    current: string,
    next: string,
    confirm: string,
  ) => {
    const security = screen.getByRole('region', { name: 'Security' })
    await user.type(within(security).getByLabelText('Current password'), current)
    await user.type(within(security).getByLabelText('New password'), next)
    await user.type(within(security).getByLabelText('Confirm new password'), confirm)
    return security
  }

  it('validates the form before calling the server', async () => {
    const user = userEvent.setup()
    await renderPage()
    const security = await fill(user, 'old-password-1', 'short', 'different')
    await user.click(within(security).getByRole('button', { name: /update password/i }))
    expect(
      within(security).getByText(/at least 12 characters/i, { selector: 'p' }),
    ).toBeInTheDocument()
    expect(within(security).getByText(/do not match/i)).toBeInTheDocument()
    expect(settingsApi.changePassword).not.toHaveBeenCalled()
  })

  it('changes the password and clears the form', async () => {
    const user = userEvent.setup()
    vi.mocked(settingsApi.changePassword).mockResolvedValue(undefined)
    await renderPage()
    const security = await fill(
      user,
      'old-password-123',
      'a-much-better-pass-1!',
      'a-much-better-pass-1!',
    )
    expect(within(security).getByText('Strong')).toBeInTheDocument()
    await user.click(within(security).getByRole('button', { name: /update password/i }))

    await waitFor(() =>
      expect(settingsApi.changePassword).toHaveBeenCalledWith({
        currentPassword: 'old-password-123',
        newPassword: 'a-much-better-pass-1!',
      }),
    )
    expect(await within(security).findByText('Password updated.')).toBeInTheDocument()
    expect(within(security).getByLabelText('Current password')).toHaveValue('')
  })

  it('reports a wrong current password on that field', async () => {
    const user = userEvent.setup()
    vi.mocked(settingsApi.changePassword).mockRejectedValue(
      httpError(400, { code: 'INCORRECT_PASSWORD', detail: 'Your current password is incorrect' }),
    )
    await renderPage()
    const security = await fill(
      user,
      'wrong-password-1',
      'a-much-better-pass-1!',
      'a-much-better-pass-1!',
    )
    await user.click(within(security).getByRole('button', { name: /update password/i }))
    const field = within(security).getByLabelText('Current password')
    await waitFor(() => expect(field).toHaveAttribute('aria-invalid', 'true'))
    expect(within(security).getByText('Your current password is incorrect')).toBeInTheDocument()
  })
})

describe('SettingsPage data export', () => {
  it('downloads a JSON copy built on the device', async () => {
    const user = userEvent.setup()
    const createObjectURL = vi.fn(() => 'blob:export')
    const revokeObjectURL = vi.fn()
    Object.assign(URL, { createObjectURL, revokeObjectURL })
    const click = vi.spyOn(HTMLAnchorElement.prototype, 'click').mockImplementation(() => {})
    await renderPage()

    await user.click(screen.getByRole('button', { name: /download my data/i }))
    expect(createObjectURL).toHaveBeenCalledTimes(1)
    const blob = (createObjectURL.mock.calls[0] as unknown as [Blob])[0]
    const exported = JSON.parse(await blob.text())
    expect(exported.account).toEqual({ username: 'sam', email: 'sam@example.com', role: 'PLAYER' })
    expect(JSON.stringify(exported)).not.toMatch(/password/i)
    expect(click).toHaveBeenCalled()
    expect(revokeObjectURL).toHaveBeenCalledWith('blob:export')
    click.mockRestore()
  })
})
