import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { AxiosError, type AxiosResponse } from 'axios'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { renderRoute } from '../../../test/renderWithProviders'
import { leaderboardApi } from '../api/leaderboardApi'
import type { LeaderboardEntry, LeaderboardPage as Board } from '../types'
import { LeaderboardPage } from './LeaderboardPage'

vi.mock('../api/leaderboardApi')

const entry = (
  rank: number,
  name: string,
  points: number,
  over: Partial<LeaderboardEntry> = {},
): LeaderboardEntry => ({
  rank,
  displayName: name,
  avatarKey: 'default',
  level: 10 + (5 - rank),
  totalPoints: points,
  currentPlayer: false,
  ...over,
})

const me = entry(12, 'Navodi', 4320, { level: 12, currentPlayer: true })

const board = (over: Partial<Board> = {}): Board => ({
  game: 'OVERALL',
  range: 'MONTHLY',
  page: 0,
  size: 10,
  totalPlayers: 12,
  totalPages: 2,
  entries: [
    entry(1, 'Kasun', 12560),
    entry(2, 'Nimali', 11920),
    entry(3, 'Dilan', 11460),
    entry(4, 'Sewmini', 10980),
  ],
  topPlayer: entry(1, 'Kasun', 12560),
  me,
  ...over,
})

const httpError = (status: number) =>
  new AxiosError('failed', String(status), undefined, undefined, {
    status,
    data: {},
  } as AxiosResponse)

beforeEach(() => {
  vi.resetAllMocks()
  vi.mocked(leaderboardApi.get).mockResolvedValue(board())
})

describe('LeaderboardPage', () => {
  it('shows ranked players, the top-player showcase and the signed-in player pinned below', async () => {
    renderRoute(<LeaderboardPage />)
    const table = await screen.findByRole('table', { name: /player rankings/i })
    const rows = within(table).getAllByRole('row').slice(1)
    expect(rows).toHaveLength(4)
    expect(within(rows[0]).getByText('Kasun')).toBeInTheDocument()
    expect(within(rows[0]).getByText('12,560')).toBeInTheDocument()
    expect(within(rows[0]).getByRole('img', { name: /gold rank/i })).toBeInTheDocument()
    expect(within(rows[1]).getByRole('img', { name: /silver rank/i })).toBeInTheDocument()
    expect(within(rows[2]).getByRole('img', { name: /bronze rank/i })).toBeInTheDocument()
    const top = screen.getByRole('complementary', { name: /top player/i })
    expect(within(top).getByText('Kasun')).toBeInTheDocument()
    expect(within(top).getByText(/12,560 points/i)).toBeInTheDocument()
    const mine = screen.getByRole('region', { name: /your ranking/i })
    expect(within(mine).getByText('#12')).toBeInTheDocument()
    expect(within(mine).getByText('Navodi')).toBeInTheDocument()
    expect(within(mine).getByText('4,320')).toBeInTheDocument()
  })

  it('shows uploaded profile pictures and falls back to the initial for players without one', async () => {
    const avatarUrl = '/api/v1/players/kasun/avatar?v=1'
    vi.mocked(leaderboardApi.get).mockResolvedValue(
      board({
        entries: [entry(1, 'Kasun', 900, { avatarUrl }), entry(2, 'Nimali', 800)],
        topPlayer: entry(1, 'Kasun', 900, { avatarUrl }),
      }),
    )
    const { container } = renderRoute(<LeaderboardPage />)
    await screen.findByRole('table')
    const images = Array.from(container.querySelectorAll('img'))
    expect(images.length).toBeGreaterThanOrEqual(2)
    expect(images.every((img) => img.getAttribute('src') === avatarUrl)).toBe(true)
    const rows = within(screen.getByRole('table')).getAllByRole('row').slice(1)
    expect(within(rows[1]).getByText('N')).toBeInTheDocument()
  })

  it('highlights the current player when they appear in the table', async () => {
    vi.mocked(leaderboardApi.get).mockResolvedValue(
      board({
        entries: [entry(1, 'Kasun', 900), entry(2, 'Navodi', 800, { currentPlayer: true })],
      }),
    )
    renderRoute(<LeaderboardPage />)
    const table = await screen.findByRole('table')
    const current = within(table)
      .getAllByRole('row')
      .filter((r) => r.getAttribute('aria-current') === 'true')
    expect(current).toHaveLength(1)
    expect(within(current[0]).getByText('Navodi')).toBeInTheDocument()
  })

  it('requests the monthly overall board first and refetches when the game tab or time range changes', async () => {
    const user = userEvent.setup()
    renderRoute(<LeaderboardPage />)
    await screen.findByRole('table')
    expect(leaderboardApi.get).toHaveBeenLastCalledWith({
      game: 'OVERALL',
      range: 'MONTHLY',
      page: 0,
      size: 10,
    })
    expect(screen.getByRole('tab', { name: 'Overall' })).toHaveAttribute('aria-selected', 'true')

    await user.click(screen.getByRole('tab', { name: 'Word Scramble' }))
    await waitFor(() =>
      expect(leaderboardApi.get).toHaveBeenLastCalledWith({
        game: 'WORD_SCRAMBLE',
        range: 'MONTHLY',
        page: 0,
        size: 10,
      }),
    )
    expect(screen.getByRole('tab', { name: 'Word Scramble' })).toHaveAttribute(
      'aria-selected',
      'true',
    )

    await user.click(screen.getByRole('tab', { name: 'Ocean Quest' }))
    await waitFor(() =>
      expect(leaderboardApi.get).toHaveBeenLastCalledWith(
        expect.objectContaining({ game: 'OCEAN_QUEST' }),
      ),
    )

    await user.selectOptions(screen.getByLabelText(/time range/i), 'WEEKLY')
    await waitFor(() =>
      expect(leaderboardApi.get).toHaveBeenLastCalledWith({
        game: 'OCEAN_QUEST',
        range: 'WEEKLY',
        page: 0,
        size: 10,
      }),
    )
  })

  it('pages through results and returns to the first page when a filter changes', async () => {
    const user = userEvent.setup()
    renderRoute(<LeaderboardPage />)
    await screen.findByText('Page 1 of 2')
    expect(screen.getByRole('button', { name: /previous/i })).toBeDisabled()

    await user.click(screen.getByRole('button', { name: /next/i }))
    await waitFor(() =>
      expect(leaderboardApi.get).toHaveBeenLastCalledWith(expect.objectContaining({ page: 1 })),
    )

    await user.click(screen.getByRole('tab', { name: 'Codebreak' }))
    await waitFor(() =>
      expect(leaderboardApi.get).toHaveBeenLastCalledWith(
        expect.objectContaining({ game: 'CODEBREAK', page: 0 }),
      ),
    )
  })

  it('disables Next on the last page', async () => {
    vi.mocked(leaderboardApi.get).mockResolvedValue(board({ totalPages: 1, totalPlayers: 4 }))
    renderRoute(<LeaderboardPage />)
    await screen.findByText('Page 1 of 1')
    expect(screen.getByRole('button', { name: /next/i })).toBeDisabled()
  })

  it('shows an empty state without a fake showcase when nobody has scored', async () => {
    vi.mocked(leaderboardApi.get).mockResolvedValue(
      board({
        totalPlayers: 0,
        totalPages: 0,
        entries: [],
        topPlayer: null,
        me: { ...me, rank: null, totalPoints: 0 },
      }),
    )
    renderRoute(<LeaderboardPage />)
    expect(await screen.findByText('No scores yet')).toBeInTheDocument()
    expect(screen.queryByRole('complementary', { name: /top player/i })).not.toBeInTheDocument()
    expect(screen.queryByRole('table')).not.toBeInTheDocument()
  })

  it('shows the player as unranked when they have no points in the window', async () => {
    vi.mocked(leaderboardApi.get).mockResolvedValue(
      board({ me: { ...me, rank: null, totalPoints: 0 } }),
    )
    renderRoute(<LeaderboardPage />)
    const mine = await screen.findByRole('region', { name: /your ranking/i })
    expect(within(mine).getByText('Unranked')).toBeInTheDocument()
  })

  it('shows an error with a retry that recovers', async () => {
    const user = userEvent.setup()
    vi.mocked(leaderboardApi.get).mockRejectedValueOnce(httpError(500))
    renderRoute(<LeaderboardPage />)
    expect(await screen.findByRole('alert')).toHaveTextContent(/could not be completed/i)
    await user.click(screen.getByRole('button', { name: /try again/i }))
    expect(await screen.findByRole('table')).toBeInTheDocument()
  })

  it('shows a loading indicator while the first request is pending', () => {
    vi.mocked(leaderboardApi.get).mockReturnValue(new Promise(() => {}))
    renderRoute(<LeaderboardPage />)
    expect(screen.getByRole('status')).toBeInTheDocument()
  })
})
