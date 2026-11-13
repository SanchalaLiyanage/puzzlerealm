import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { AxiosError, type AxiosResponse } from 'axios'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { renderRoute } from '../../../test/renderWithProviders'
import { rewardsApi } from '../api/rewardsApi'
import type { CatalogItem, RewardsOverview } from '../types'
import { RewardsPage } from './RewardsPage'

vi.mock('../api/rewardsApi')

const item = (
  code: string,
  name: string,
  cost: number,
  over: Partial<CatalogItem> = {},
): CatalogItem => ({
  code,
  name,
  description: `${name} description`,
  icon: 'gift',
  cost,
  affordable: true,
  limitReached: false,
  owned: 0,
  ...over,
})

const overview = (over: Partial<RewardsOverview> = {}): RewardsOverview => ({
  summary: {
    availablePoints: 1200,
    lifetimePoints: 4320,
    rewardsClaimed: 12,
    achievementsUnlocked: 5,
    achievementsTotal: 6,
    nextReward: { code: 'PREMIUM_BADGE', name: 'Premium Badge', cost: 2000, pointsNeeded: 800 },
  },
  catalog: [
    item('EXTRA_TIME', '+1 Extra Time', 500),
    item('EXTRA_LIFE', '+1 Life', 750),
    item('HINT_PACK', 'Hint Pack', 1000),
    item('PREMIUM_BADGE', 'Premium Badge', 2000, { affordable: false }),
  ],
  redemptions: [],
  achievements: [
    {
      code: 'FIRST_WIN',
      title: 'First Win',
      description: 'Solve your first puzzle.',
      icon: 'trophy',
      unlocked: true,
      unlockedAt: '2026-06-01T10:00:00Z',
      progress: 1,
      target: 1,
    },
    {
      code: 'TEN_WINS',
      title: 'Ten Wins',
      description: 'Solve ten puzzles.',
      icon: 'flame',
      unlocked: false,
      unlockedAt: null,
      progress: 4,
      target: 10,
    },
  ],
  ...over,
})

const httpError = (status: number, data: object = {}) =>
  new AxiosError('failed', String(status), undefined, undefined, { status, data } as AxiosResponse)

beforeEach(() => {
  vi.resetAllMocks()
  vi.mocked(rewardsApi.overview).mockResolvedValue(overview())
})

describe('RewardsPage', () => {
  it('shows the summary, the store and the progress toward the next reward', async () => {
    renderRoute(<RewardsPage />)
    const summary = await screen.findByRole('region', { name: /rewards summary/i })
    expect(within(summary).getByText('1,200')).toBeInTheDocument()
    expect(within(summary).getByText('12')).toBeInTheDocument()
    expect(within(summary).getByText('5')).toBeInTheDocument()

    expect(
      within(screen.getByRole('list', { name: /reward store/i })).getAllByRole('listitem'),
    ).toHaveLength(4)
    const progress = screen.getByRole('progressbar', { name: /next reward/i })
    expect(progress).toHaveAttribute('aria-valuenow', '1200')
    expect(progress).toHaveAttribute('aria-valuemax', '2000')
    expect(screen.getByText(/800 to go/i)).toBeInTheDocument()
  })

  it('disables items the player cannot afford and marks one-per-player items they own', async () => {
    vi.mocked(rewardsApi.overview).mockResolvedValue(
      overview({
        catalog: [
          item('HINT_PACK', 'Hint Pack', 1000),
          item('PREMIUM_BADGE', 'Premium Badge', 2000, {
            limitReached: true,
            owned: 1,
            affordable: false,
          }),
          item('EXTRA_LIFE', '+1 Life', 3000, { affordable: false }),
        ],
      }),
    )
    renderRoute(<RewardsPage />)
    expect(await screen.findByRole('button', { name: 'Redeem Hint Pack' })).toBeEnabled()
    expect(screen.getByRole('button', { name: 'Redeem +1 Life' })).toBeDisabled()
    expect(screen.queryByRole('button', { name: 'Redeem Premium Badge' })).not.toBeInTheDocument()
    expect(screen.getByText('In your collection')).toBeInTheDocument()
  })

  it('filters the store by affordability', async () => {
    const user = userEvent.setup()
    renderRoute(<RewardsPage />)
    await screen.findByRole('list', { name: /reward store/i })
    await user.selectOptions(screen.getByLabelText(/filter rewards/i), 'AFFORDABLE')
    expect(
      within(screen.getByRole('list', { name: /reward store/i })).getAllByRole('listitem'),
    ).toHaveLength(3)
    await user.selectOptions(screen.getByLabelText(/filter rewards/i), 'LOCKED')
    expect(
      within(screen.getByRole('list', { name: /reward store/i })).getAllByRole('listitem'),
    ).toHaveLength(1)
  })

  it('asks for confirmation, redeems on the server and shows the refreshed balance', async () => {
    const user = userEvent.setup()
    const after = overview({
      summary: { ...overview().summary, availablePoints: 200, rewardsClaimed: 13 },
      redemptions: [
        {
          id: 'r1',
          code: 'HINT_PACK',
          name: 'Hint Pack',
          icon: 'shield',
          cost: 1000,
          redeemedAt: '2026-06-10T12:00:00Z',
        },
      ],
    })
    vi.mocked(rewardsApi.redeem).mockResolvedValue(after)
    renderRoute(<RewardsPage />)

    await user.click(await screen.findByRole('button', { name: 'Redeem Hint Pack' }))
    const dialog = screen.getByRole('dialog', { name: /redeem hint pack/i })
    expect(within(dialog).getByText('200 points')).toBeInTheDocument()
    expect(rewardsApi.redeem).not.toHaveBeenCalled()

    await user.click(within(dialog).getByRole('button', { name: /confirm redeem/i }))
    await waitFor(() => expect(rewardsApi.redeem).toHaveBeenCalledWith('HINT_PACK'))
    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument())
    expect(await screen.findByText(/hint pack added to my rewards/i)).toBeInTheDocument()
    expect(
      within(screen.getByRole('region', { name: /rewards summary/i })).getByText('200'),
    ).toBeInTheDocument()

    await user.click(screen.getByRole('tab', { name: 'My Rewards' }))
    expect(
      within(screen.getByRole('list', { name: /claimed rewards/i })).getByText('Hint Pack'),
    ).toBeInTheDocument()
  })

  it('cancelling the dialog spends nothing', async () => {
    const user = userEvent.setup()
    renderRoute(<RewardsPage />)
    await user.click(await screen.findByRole('button', { name: 'Redeem +1 Life' }))
    await user.click(screen.getByRole('button', { name: 'Cancel' }))
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
    expect(rewardsApi.redeem).not.toHaveBeenCalled()
  })

  it('keeps the dialog open and shows the server reason when the redemption is rejected', async () => {
    const user = userEvent.setup()
    vi.mocked(rewardsApi.redeem).mockRejectedValue(
      httpError(409, { detail: 'You need 5 more points to redeem Hint Pack' }),
    )
    renderRoute(<RewardsPage />)
    await user.click(await screen.findByRole('button', { name: 'Redeem Hint Pack' }))
    await user.click(screen.getByRole('button', { name: /confirm redeem/i }))
    expect(await within(screen.getByRole('dialog')).findByRole('alert')).toHaveTextContent(
      'You need 5 more points',
    )
  })

  it('shows an empty state for My Rewards and achievement progress', async () => {
    const user = userEvent.setup()
    renderRoute(<RewardsPage />)
    await user.click(await screen.findByRole('tab', { name: 'My Rewards' }))
    expect(screen.getByText('No rewards claimed yet')).toBeInTheDocument()

    await user.click(screen.getByRole('tab', { name: 'Achievements' }))
    const list = screen.getByRole('list', { name: /achievements/i })
    expect(within(list).getByRole('listitem', { name: /first win, unlocked/i })).toBeInTheDocument()
    const locked = within(list).getByRole('listitem', { name: /ten wins, locked/i })
    expect(within(locked).getByText('4 / 10')).toBeInTheDocument()
  })

  it('shows an error with a retry that recovers', async () => {
    const user = userEvent.setup()
    vi.mocked(rewardsApi.overview).mockRejectedValueOnce(httpError(500))
    renderRoute(<RewardsPage />)
    expect(await screen.findByRole('alert')).toHaveTextContent(/could not be completed/i)
    await user.click(screen.getByRole('button', { name: /try again/i }))
    expect(await screen.findByRole('region', { name: /rewards summary/i })).toBeInTheDocument()
  })

  it('shows a loading indicator while the first request is pending', () => {
    vi.mocked(rewardsApi.overview).mockReturnValue(new Promise(() => {}))
    renderRoute(<RewardsPage />)
    expect(screen.getByRole('status', { name: /loading/i })).toBeInTheDocument()
  })
})
