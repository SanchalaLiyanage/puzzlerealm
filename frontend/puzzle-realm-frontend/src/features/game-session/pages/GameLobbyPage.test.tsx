import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { renderRoute } from '../../../test/renderWithProviders'
import { settingsApi } from '../../settings/api/settingsApi'
import { gameSessionApi } from '../api/gameSessionApi'
import { GameLobbyPage } from './GameLobbyPage'

vi.mock('../api/gameSessionApi')
vi.mock('../../settings/api/settingsApi')
vi.mock('../../auth/hooks/useAuth', () => ({ useAuth: () => ({ data: { displayName: 'Sam' } }) }))

const started = {
  id: 'new-session',
  gameType: 'CODEBREAK',
  difficulty: 'HARD',
  status: 'ACTIVE',
  remainingLives: 3,
  score: 0,
  deadline: new Date().toISOString(),
  recovery: {
    available: false,
    sourceRoundId: null,
    recoveriesUsed: 0,
    recoveriesRemaining: 1,
    challengeId: null,
    challengeStatus: null,
    reservationInProgress: false,
  },
} as const

beforeEach(() => {
  vi.resetAllMocks()
  vi.mocked(gameSessionApi.active).mockResolvedValue(null)
  vi.mocked(settingsApi.get).mockResolvedValue({
    appearance: { textSize: 'MEDIUM', reducedMotion: false },
    gameplay: { preferredDifficulty: 'EASY' },
    notifications: { rewardAlerts: true, leaderboardAlerts: true, weeklyDigest: false },
    privacy: { showOnLeaderboard: true },
    updatedAt: null,
  })
})

describe('Game lobby', () => {
  it('starts on the difficulty saved in settings until the player picks another', async () => {
    vi.mocked(settingsApi.get).mockResolvedValue({
      appearance: { textSize: 'MEDIUM', reducedMotion: false },
      gameplay: { preferredDifficulty: 'HARD' },
      notifications: { rewardAlerts: true, leaderboardAlerts: true, weeklyDigest: false },
      privacy: { showOnLeaderboard: true },
      updatedAt: null,
    })
    renderRoute(<GameLobbyPage />)
    await waitFor(() => expect(screen.getByRole('radio', { name: 'Hard' })).toBeChecked())
    await userEvent.setup().click(screen.getByRole('radio', { name: 'Easy' }))
    expect(screen.getByRole('radio', { name: 'Easy' })).toBeChecked()
  })

  it('lets the player pick a difficulty and shows its rules', async () => {
    renderRoute(<GameLobbyPage />)
    const user = userEvent.setup()
    expect(screen.getByText(/3 digits · 8 attempts/)).toBeInTheDocument()
    await user.click(screen.getByRole('radio', { name: 'Medium' }))
    expect(screen.getByText(/4 digits · 7 attempts/)).toBeInTheDocument()
    await user.click(screen.getByRole('radio', { name: 'Hard' }))
    expect(screen.getByText(/5 digits · 6 attempts/)).toBeInTheDocument()
    expect(screen.getByRole('radio', { name: 'Hard' })).toBeChecked()
  })

  it('starts a CODEBREAK session with the chosen difficulty and opens the game', async () => {
    vi.mocked(gameSessionApi.start).mockResolvedValue({ ...started })
    renderRoute(<GameLobbyPage />, { path: '/', url: '/' })
    const user = userEvent.setup()
    await user.click(screen.getByRole('radio', { name: 'Hard' }))
    await user.click(screen.getByRole('button', { name: /start codebreak/i }))
    await waitFor(() =>
      expect(gameSessionApi.start).toHaveBeenCalledWith({
        gameType: 'CODEBREAK',
        difficulty: 'HARD',
      }),
    )
    expect(await screen.findByText('elsewhere')).toBeInTheDocument() // navigated to /play/codebreak/new-session
  })

  it('offers to resume an unfinished game', async () => {
    vi.mocked(gameSessionApi.active).mockResolvedValue({ ...started, id: 'old-session' })
    renderRoute(<GameLobbyPage />)
    expect(await screen.findByRole('link', { name: /resume/i })).toHaveAttribute(
      'href',
      '/play/codebreak/old-session',
    )
  })

  it('shows Word Scramble rules and starts a WORD_SCRAMBLE session that opens its own screen', async () => {
    vi.mocked(gameSessionApi.start).mockResolvedValue({
      ...started,
      gameType: 'WORD_SCRAMBLE',
      id: 'ws-1',
      difficulty: 'MEDIUM',
    })
    renderRoute(<GameLobbyPage />, { path: '/', url: '/' })
    const user = userEvent.setup()
    await user.click(screen.getByRole('radio', { name: /word scramble/i }))
    expect(screen.getByText(/3–4 letters · 5 attempts · 2:00/)).toBeInTheDocument()
    await user.click(screen.getByRole('radio', { name: 'Medium' }))
    expect(screen.getByText(/5–6 letters · 4 attempts · 1:30/)).toBeInTheDocument()
    expect(screen.getByRole('button', { name: /start word scramble/i })).toBeEnabled()
    await user.click(screen.getByRole('button', { name: /start word scramble/i }))
    await waitFor(() =>
      expect(gameSessionApi.start).toHaveBeenCalledWith({
        gameType: 'WORD_SCRAMBLE',
        difficulty: 'MEDIUM',
      }),
    )
    expect(await screen.findByText('elsewhere')).toBeInTheDocument() // navigated to /play/word-scramble/ws-1
  })

  it('offers to resume an unfinished Word Scramble game at its own route', async () => {
    vi.mocked(gameSessionApi.active).mockResolvedValue({
      ...started,
      gameType: 'WORD_SCRAMBLE',
      id: 'ws-old',
    })
    renderRoute(<GameLobbyPage />)
    expect(await screen.findByRole('link', { name: /resume/i })).toHaveAttribute(
      'href',
      '/play/word-scramble/ws-old',
    )
    expect(screen.getByText(/unfinished/i)).toHaveTextContent(/Word Scramble/)
  })
})
