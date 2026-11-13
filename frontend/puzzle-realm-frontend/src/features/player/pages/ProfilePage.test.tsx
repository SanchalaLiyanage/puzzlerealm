import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { renderRoute } from '../../../test/renderWithProviders'
import { rewardsApi } from '../../rewards/api/rewardsApi'
import type { RewardsOverview } from '../../rewards/types'
import { playerApi, statisticsApi, type PlayerIdentity } from '../api/playerApi'
import { ProfilePage } from './ProfilePage'

vi.mock('../api/playerApi')
vi.mock('../../rewards/api/rewardsApi')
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

const identity = (over: Partial<PlayerIdentity> = {}): PlayerIdentity => ({
  playerId: 'p1',
  username: 'sam',
  displayName: 'Captain Sam',
  avatarKey: 'default',
  level: 3,
  experiencePoints: 1200,
  ...over,
})

const overview: RewardsOverview = {
  summary: {
    availablePoints: 900,
    lifetimePoints: 1500,
    rewardsClaimed: 2,
    achievementsUnlocked: 1,
    achievementsTotal: 2,
    nextReward: null,
  },
  catalog: [],
  redemptions: [],
  achievements: [
    {
      code: 'A',
      title: 'First Win',
      description: 'Win a game',
      icon: 'trophy',
      unlocked: true,
      unlockedAt: '2026-11-01T00:00:00Z',
      progress: 1,
      target: 1,
    },
    {
      code: 'B',
      title: 'Ten Wins',
      description: 'Win ten games',
      icon: 'crown',
      unlocked: false,
      unlockedAt: null,
      progress: 4,
      target: 10,
    },
  ],
}

beforeEach(() => {
  vi.resetAllMocks()
  vi.mocked(playerApi.me).mockResolvedValue(identity())
  vi.mocked(statisticsApi.mine).mockResolvedValue({
    gamesPlayed: 10,
    gamesWon: 6,
    gamesLost: 4,
    winRate: 60,
    totalScore: 3200,
    bestScore: 540,
    byGame: [
      {
        gameType: 'CODEBREAK',
        gamesPlayed: 10,
        gamesWon: 6,
        gamesLost: 4,
        winRate: 60,
        totalScore: 3200,
        bestScore: 540,
      },
    ],
  })
  vi.mocked(rewardsApi.overview).mockResolvedValue(overview)
  URL.createObjectURL = vi.fn(() => 'blob:preview')
  URL.revokeObjectURL = vi.fn()
})

describe('ProfilePage', () => {
  it('shows identity, level progress, statistics and achievements', async () => {
    renderRoute(<ProfilePage />)
    expect(await screen.findByRole('heading', { name: 'Captain Sam' })).toBeInTheDocument()
    expect(screen.getByText('Level 3')).toBeInTheDocument()
    expect(screen.getByText('300 XP to level 4')).toBeInTheDocument()
    expect(await screen.findByText('60%')).toBeInTheDocument()
    expect(await screen.findByText('First Win')).toBeInTheDocument()
    expect(screen.getByRole('progressbar', { name: 'Codebreak win rate' })).toHaveAttribute(
      'aria-valuenow',
      '60',
    )
    expect(screen.getByRole('progressbar', { name: 'Ten Wins progress' })).toHaveAttribute(
      'aria-valuenow',
      '4',
    )
  })

  it('offers to upload a photo and no remove button until one exists', async () => {
    renderRoute(<ProfilePage />)
    expect(await screen.findByRole('button', { name: /Upload photo/ })).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: /Remove/ })).not.toBeInTheDocument()
  })

  it('rejects an unsupported file before opening the editor', async () => {
    renderRoute(<ProfilePage />)
    await screen.findByRole('heading', { name: 'Captain Sam' })
    const svg = new File(['<svg/>'], 'logo.svg', { type: 'image/svg+xml' })
    await userEvent.upload(screen.getByTestId('avatar-file-input'), svg, { applyAccept: false })
    expect(await screen.findByRole('alert')).toHaveTextContent('JPEG, PNG or WebP')
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
  })

  it('opens the editor for a valid picture and closes it on cancel, releasing the preview URL', async () => {
    renderRoute(<ProfilePage />)
    await screen.findByRole('heading', { name: 'Captain Sam' })
    await userEvent.upload(
      screen.getByTestId('avatar-file-input'),
      new File(['x'], 'me.png', { type: 'image/png' }),
    )
    expect(await screen.findByRole('dialog', { name: 'Adjust your photo' })).toBeInTheDocument()
    await userEvent.click(screen.getByRole('button', { name: 'Cancel' }))
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
    expect(URL.revokeObjectURL).toHaveBeenCalledWith('blob:preview')
  })

  it('removes the uploaded picture and falls back to the built-in avatar', async () => {
    vi.mocked(playerApi.me).mockResolvedValue(
      identity({ avatarUrl: '/api/v1/players/sam/avatar?v=1' }),
    )
    vi.mocked(playerApi.removeAvatar).mockResolvedValue(identity())
    renderRoute(<ProfilePage />)
    await userEvent.click(await screen.findByRole('button', { name: /Remove/ }))
    await waitFor(() => expect(playerApi.removeAvatar).toHaveBeenCalled())
    expect(await screen.findByRole('button', { name: /Upload photo/ })).toBeInTheDocument()
  })
})
