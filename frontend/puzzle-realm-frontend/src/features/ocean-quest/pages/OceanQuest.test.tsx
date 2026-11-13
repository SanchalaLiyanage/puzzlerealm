import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { AxiosError, type AxiosResponse } from 'axios'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { showcaseGames } from '../../landing/data'
import { GameCard } from '../../landing/components/GameShowcase'
import { oceanQuestApi } from '../api/oceanQuestApi'
import type { Challenge, Mission, Run, Stats } from '../types'
import { OceanQuestPage } from './OceanQuestPage'
import { OceanQuestRunPage } from './OceanQuestRunPage'

vi.mock('../api/oceanQuestApi')

const soon = (ms: number) => new Date(Date.now() + ms).toISOString()

const coral: Mission = {
  code: 'CORAL_FRONTIER',
  name: 'Coral Frontier',
  tagline: 'Sunlit shallows.',
  difficulty: 'EASY',
  challengeCount: 2,
  secondsPerChallenge: 45,
  maxAttempts: 3,
  basePoints: 100,
  unlocked: true,
  unlockRequirement: null,
  bestScore: 420,
  timesPassed: 1,
  activeRunId: null,
}
const twilight: Mission = {
  ...coral,
  code: 'TWILIGHT_CURRENT',
  name: 'Twilight Current',
  difficulty: 'MEDIUM',
  unlocked: false,
  unlockRequirement: 'Pass Coral Frontier to unlock',
  bestScore: 0,
  timesPassed: 0,
}

const stats: Stats = {
  missionsPlayed: 3,
  missionsPassed: 2,
  challengesAttempted: 12,
  challengesSolved: 9,
  accuracy: 0.75,
  totalPoints: 1450,
  bestStreak: 4,
  achievements: [
    {
      code: 'FIRST_CATCH',
      title: 'First Catch',
      description: 'Count your first school.',
      unlocked: true,
      unlockedAt: new Date().toISOString(),
    },
    {
      code: 'DEEP_DIVER',
      title: 'Deep Diver',
      description: 'Pass Abyssal Depths.',
      unlocked: false,
    },
  ],
}

const challenge = (over: Partial<Challenge> = {}): Challenge => ({
  id: 'c1',
  number: 1,
  imageUrl: 'https://fish.example/pic1.png',
  status: 'ACTIVE',
  maxAttempts: 3,
  attemptsUsed: 0,
  attemptsRemaining: 3,
  issuedAt: soon(-1000),
  deadlineAt: soon(44_000),
  earnedPoints: 0,
  ...over,
})

const run = (over: Partial<Run> = {}): Run => ({
  id: 'run-1',
  missionCode: 'CORAL_FRONTIER',
  missionName: 'Coral Frontier',
  difficulty: 'EASY',
  status: 'ACTIVE',
  passed: false,
  totalChallenges: 2,
  finishedChallenges: 0,
  correctCount: 0,
  score: 0,
  currentStreak: 0,
  bestStreak: 0,
  accuracy: 0,
  startedAt: new Date().toISOString(),
  serverTime: new Date().toISOString(),
  needsChallenge: true,
  challenge: null,
  results: [],
  ...over,
})

const httpError = (status: number, data: unknown = {}) =>
  new AxiosError('failed', String(status), undefined, undefined, { status, data } as AxiosResponse)

function renderApp(url: string) {
  const client = new QueryClient({
    defaultOptions: {
      queries: { retry: false, refetchOnWindowFocus: false },
      mutations: { retry: false },
    },
  })
  return render(
    <QueryClientProvider client={client}>
      <MemoryRouter initialEntries={[url]}>
        <Routes>
          <Route path="/games/ocean-quest" element={<OceanQuestPage />} />
          <Route path="/games/ocean-quest/run/:runId" element={<OceanQuestRunPage />} />
          <Route path="*" element={<p>elsewhere</p>} />
        </Routes>
      </MemoryRouter>
    </QueryClientProvider>,
  )
}

beforeEach(() => {
  vi.resetAllMocks()
  vi.mocked(oceanQuestApi.missions).mockResolvedValue([coral, twilight])
  vi.mocked(oceanQuestApi.stats).mockResolvedValue(stats)
  vi.mocked(oceanQuestApi.history).mockResolvedValue([])
  vi.mocked(oceanQuestApi.leaderboard).mockResolvedValue([
    { rank: 1, displayName: 'Marina', score: 900 },
  ])
})

describe('dashboard card', () => {
  it('shows Ocean Quest (not Fish Rescue) and links to the game', () => {
    const card = showcaseGames.find((g) => g.id === 'ocean-quest')
    expect(card?.title).toBe('OCEAN QUEST')
    expect(showcaseGames.some((g) => g.title === 'FISH RESCUE')).toBe(false)
    render(
      <MemoryRouter>
        <GameCard game={card!} />
      </MemoryRouter>,
    )
    expect(screen.getByRole('link', { name: /play ocean quest/i })).toHaveAttribute(
      'href',
      '/games/ocean-quest',
    )
  })
})

describe('Ocean Quest landing and mission selection', () => {
  it('lists missions with rules, best score, lock state, stats, achievements and the leaderboard', async () => {
    renderApp('/games/ocean-quest')
    const open = await screen.findByRole('article', { name: 'Coral Frontier' })
    expect(within(open).getByText('2 pictures')).toBeInTheDocument()
    expect(within(open).getByText('45s each')).toBeInTheDocument()
    expect(within(open).getByText('420')).toBeInTheDocument()
    expect(within(open).getByRole('button', { name: /start mission/i })).toBeEnabled()
    const locked = screen.getByRole('article', { name: 'Twilight Current' })
    expect(within(locked).getByText(/pass coral frontier to unlock/i)).toBeInTheDocument()
    expect(within(locked).queryByRole('button')).not.toBeInTheDocument()
    expect(await screen.findByText('1,450')).toBeInTheDocument()
    expect(screen.getByText('75%')).toBeInTheDocument()
    expect(screen.getByText(/first catch/i)).toBeInTheDocument()
    expect(await screen.findByText('Marina')).toBeInTheDocument()
  })

  it('reports a load failure and can retry', async () => {
    vi.mocked(oceanQuestApi.missions).mockRejectedValueOnce(httpError(500))
    renderApp('/games/ocean-quest')
    expect(await screen.findByRole('alert')).toBeInTheDocument()
    await userEvent.setup().click(screen.getByRole('button', { name: /try again/i }))
    expect(await screen.findByRole('article', { name: 'Coral Frontier' })).toBeInTheDocument()
  })

  it('offers to resume an unfinished mission without creating a new run', async () => {
    vi.mocked(oceanQuestApi.missions).mockResolvedValue([
      { ...coral, activeRunId: 'run-9' },
      twilight,
    ])
    vi.mocked(oceanQuestApi.run).mockResolvedValue(
      run({ id: 'run-9', needsChallenge: false, challenge: challenge() }),
    )
    renderApp('/games/ocean-quest')
    await userEvent.setup().click(await screen.findByRole('button', { name: /resume mission/i }))
    expect(await screen.findByRole('button', { name: /submit answer/i })).toBeInTheDocument()
    expect(oceanQuestApi.start).not.toHaveBeenCalled()
  })
})

describe('complete flow: Ocean Quest → mission → Fish API picture → answer → score → results', () => {
  it('plays a whole mission', async () => {
    const solved1 = challenge({
      status: 'SOLVED',
      attemptsUsed: 1,
      attemptsRemaining: 2,
      earnedPoints: 170,
      revealedFishCount: 3,
    })
    const solved2 = challenge({
      id: 'c2',
      number: 2,
      imageUrl: 'https://fish.example/pic2.png',
      status: 'SOLVED',
      attemptsUsed: 1,
      attemptsRemaining: 2,
      earnedPoints: 175,
      revealedFishCount: 5,
    })
    vi.mocked(oceanQuestApi.start).mockResolvedValue(run())
    vi.mocked(oceanQuestApi.run).mockResolvedValue(run())
    vi.mocked(oceanQuestApi.challenge)
      .mockResolvedValueOnce(run({ needsChallenge: false, challenge: challenge() }))
      .mockResolvedValueOnce(
        run({
          finishedChallenges: 1,
          correctCount: 1,
          score: 170,
          currentStreak: 1,
          bestStreak: 1,
          accuracy: 1,
          results: [solved1],
          needsChallenge: false,
          challenge: challenge({ id: 'c2', number: 2, imageUrl: 'https://fish.example/pic2.png' }),
        }),
      )
    vi.mocked(oceanQuestApi.answer)
      .mockResolvedValueOnce({
        correct: true,
        challengeStatus: 'SOLVED',
        attemptsRemaining: 2,
        pointsEarned: 170,
        breakdown: { base: 100, timeBonus: 50, attemptBonus: 20, streakBonus: 0 },
        revealedFishCount: 3,
        run: run({
          finishedChallenges: 1,
          correctCount: 1,
          score: 170,
          currentStreak: 1,
          bestStreak: 1,
          accuracy: 1,
          results: [solved1],
          needsChallenge: true,
          challenge: null,
        }),
      })
      .mockResolvedValueOnce({
        correct: true,
        challengeStatus: 'SOLVED',
        attemptsRemaining: 2,
        pointsEarned: 175,
        breakdown: { base: 100, timeBonus: 50, attemptBonus: 20, streakBonus: 5 },
        revealedFishCount: 5,
        run: run({
          status: 'PASSED',
          passed: true,
          finishedChallenges: 2,
          correctCount: 2,
          score: 345,
          currentStreak: 2,
          bestStreak: 2,
          accuracy: 1,
          results: [solved1, solved2],
          needsChallenge: false,
          challenge: null,
        }),
      })

    renderApp('/games/ocean-quest')
    const user = userEvent.setup()
    await user.click(await screen.findByRole('button', { name: /start mission/i }))

    // A real Fish API picture, a running clock, and no answer in sight.
    const image = await screen.findByRole('img', { name: /count the fish/i })
    expect(image).toHaveAttribute('src', 'https://fish.example/pic1.png')
    expect(screen.getByText('3 / 3')).toBeInTheDocument()
    expect(screen.queryByText(/there (was|were)/i)).not.toBeInTheDocument()

    await user.type(screen.getByLabelText(/your count/i), '3')
    await user.click(screen.getByRole('button', { name: /submit answer/i }))
    expect(await screen.findByRole('heading', { name: /nicely counted/i })).toBeInTheDocument()
    expect(screen.getByText('+170')).toBeInTheDocument()
    expect(screen.getByText(/there were/i)).toHaveTextContent('3')
    expect(screen.getByText('Speed').nextSibling).toHaveTextContent('+50')
    const request = vi.mocked(oceanQuestApi.answer).mock.calls[0][2]
    expect(request.fishCount).toBe(3)
    expect(request.requestId).toMatch(/[0-9a-f-]{36}/)

    await user.click(screen.getByRole('button', { name: /next picture/i }))
    expect(await screen.findByRole('img', { name: /count the fish/i })).toHaveAttribute(
      'src',
      'https://fish.example/pic2.png',
    )
    await user.type(screen.getByLabelText(/your count/i), '5')
    await user.click(screen.getByRole('button', { name: /submit answer/i }))
    await user.click(await screen.findByRole('button', { name: /view mission results/i }))

    expect(await screen.findByRole('heading', { name: /mission cleared/i })).toBeInTheDocument()
    expect(screen.getByText('345')).toBeInTheDocument()
    expect(screen.getByText('100%')).toBeInTheDocument()
    expect(
      screen.getAllByRole('listitem').some((li) => li.textContent?.includes('#2 · 5 fish')),
    ).toBe(true)
    expect(screen.getByRole('link', { name: /all missions/i })).toHaveAttribute(
      'href',
      '/games/ocean-quest',
    )
    expect(oceanQuestApi.challenge).toHaveBeenCalledTimes(2)
  })
})

describe('gameplay feedback and failure handling', () => {
  const play = () => {
    vi.mocked(oceanQuestApi.run).mockResolvedValue(
      run({ needsChallenge: false, challenge: challenge() }),
    )
    renderApp('/games/ocean-quest/run/run-1')
  }

  it('keeps the picture open after a wrong answer and says how many tries are left', async () => {
    play()
    vi.mocked(oceanQuestApi.answer).mockResolvedValue({
      correct: false,
      challengeStatus: 'ACTIVE',
      attemptsRemaining: 2,
      pointsEarned: 0,
      run: run({
        needsChallenge: false,
        challenge: challenge({ attemptsUsed: 1, attemptsRemaining: 2 }),
      }),
    })
    const user = userEvent.setup()
    await user.type(await screen.findByLabelText(/your count/i), '9')
    await user.click(screen.getByRole('button', { name: /submit answer/i }))
    expect(await screen.findByText(/not quite\. 2 tries left/i)).toBeInTheDocument()
    expect(screen.getByLabelText(/your count/i)).toHaveValue('')
    expect(screen.getByText('2 / 3')).toBeInTheDocument()
    expect(screen.queryByText(/there (was|were)/i)).not.toBeInTheDocument()
  })

  it('validates input before calling the server and ignores non-digits', async () => {
    play()
    const user = userEvent.setup()
    await user.type(await screen.findByLabelText(/your count/i), 'ab')
    expect(screen.getByLabelText(/your count/i)).toHaveValue('')
    await user.click(screen.getByRole('button', { name: /submit answer/i }))
    expect(await screen.findByRole('alert')).toHaveTextContent(/enter how many fish/i)
    expect(oceanQuestApi.answer).not.toHaveBeenCalled()
  })

  it('keeps the same requestId when a network failure is retried', async () => {
    play()
    vi.mocked(oceanQuestApi.answer)
      .mockRejectedValueOnce(new AxiosError('Network Error'))
      .mockResolvedValueOnce({
        correct: false,
        challengeStatus: 'ACTIVE',
        attemptsRemaining: 2,
        pointsEarned: 0,
        run: run({ needsChallenge: false, challenge: challenge({ attemptsRemaining: 2 }) }),
      })
    const user = userEvent.setup()
    await user.type(await screen.findByLabelText(/your count/i), '4')
    await user.click(screen.getByRole('button', { name: /submit answer/i }))
    expect(await screen.findByText(/cannot reach the server/i)).toBeInTheDocument()
    expect(screen.getByLabelText(/your count/i)).toHaveValue('4')
    await user.click(screen.getByRole('button', { name: /submit answer/i }))
    await waitFor(() => expect(oceanQuestApi.answer).toHaveBeenCalledTimes(2))
    const [first, second] = vi.mocked(oceanQuestApi.answer).mock.calls
    expect(second[2].requestId).toBe(first[2].requestId)
  })

  it('resyncs with the server when it says the picture is already settled (409)', async () => {
    play()
    vi.mocked(oceanQuestApi.answer).mockRejectedValue(
      httpError(409, { detail: 'Challenge is not active' }),
    )
    const user = userEvent.setup()
    await user.type(await screen.findByLabelText(/your count/i), '4')
    vi.mocked(oceanQuestApi.run).mockClear()
    await user.click(screen.getByRole('button', { name: /submit answer/i }))
    await waitFor(() => expect(oceanQuestApi.run).toHaveBeenCalled())
  })

  it('explains a Fish API outage, keeps the mission, and lets the player retry', async () => {
    vi.mocked(oceanQuestApi.run).mockResolvedValue(run())
    vi.mocked(oceanQuestApi.challenge)
      .mockRejectedValueOnce(httpError(503, { code: 'FISH_GAME_PROVIDER_UNAVAILABLE' }))
      .mockResolvedValueOnce(run({ needsChallenge: false, challenge: challenge() }))
    renderApp('/games/ocean-quest/run/run-1')
    expect(await screen.findByRole('alert')).toHaveTextContent(/not answering right now/i)
    await userEvent.setup().click(screen.getByRole('button', { name: /try again/i }))
    expect(await screen.findByRole('button', { name: /submit answer/i })).toBeInTheDocument()
  })

  it('closes the picture when the server deadline passes and shows the timeout outcome', async () => {
    const timedOut = challenge({ status: 'TIMED_OUT', earnedPoints: 0, revealedFishCount: 4 })
    vi.mocked(oceanQuestApi.run)
      .mockResolvedValueOnce(
        run({ needsChallenge: false, challenge: challenge({ deadlineAt: soon(700) }) }),
      )
      .mockResolvedValue(
        run({ finishedChallenges: 1, results: [timedOut], needsChallenge: true, challenge: null }),
      )
    vi.mocked(oceanQuestApi.challenge).mockReturnValue(new Promise(() => undefined))
    renderApp('/games/ocean-quest/run/run-1')
    expect(await screen.findByRole('button', { name: /submit answer/i })).toBeInTheDocument()
    expect(
      await screen.findByRole('heading', { name: /time’s up/i }, { timeout: 5000 }),
    ).toBeInTheDocument()
    expect(screen.getByText(/there were/i)).toHaveTextContent('4')
    expect(screen.queryByRole('button', { name: /submit answer/i })).not.toBeInTheDocument()
  })
})

describe('refresh recovery and ownership', () => {
  it('restores an in-progress mission straight to the current picture without replaying earlier outcomes', async () => {
    const earlier = challenge({
      id: 'c0',
      status: 'SOLVED',
      earnedPoints: 150,
      revealedFishCount: 2,
    })
    vi.mocked(oceanQuestApi.run).mockResolvedValue(
      run({
        totalChallenges: 5,
        finishedChallenges: 1,
        correctCount: 1,
        score: 150,
        results: [earlier],
        needsChallenge: false,
        challenge: challenge({ id: 'c1', number: 2, attemptsUsed: 1, attemptsRemaining: 2 }),
      }),
    )
    renderApp('/games/ocean-quest/run/run-1')
    expect(await screen.findByRole('button', { name: /submit answer/i })).toBeInTheDocument()
    expect(screen.queryByRole('heading', { name: /nicely counted/i })).not.toBeInTheDocument()
    expect(screen.getByText('150')).toBeInTheDocument()
    expect(screen.getByText('2 / 3')).toBeInTheDocument()
    expect(oceanQuestApi.challenge).not.toHaveBeenCalled() // the existing picture is reused, never re-drawn
  })

  it('opens a finished mission on its results', async () => {
    const results = [
      challenge({ status: 'SOLVED', earnedPoints: 170, revealedFishCount: 3 }),
      challenge({ id: 'c2', number: 2, status: 'FAILED', revealedFishCount: 6 }),
    ]
    vi.mocked(oceanQuestApi.run).mockResolvedValue(
      run({
        status: 'FAILED',
        finishedChallenges: 2,
        correctCount: 1,
        score: 170,
        accuracy: 0.5,
        results,
        needsChallenge: false,
      }),
    )
    renderApp('/games/ocean-quest/run/run-1')
    expect(await screen.findByRole('heading', { name: /mission not cleared/i })).toBeInTheDocument()
    expect(screen.getByRole('button', { name: /dive again/i })).toBeEnabled()
    expect(screen.queryByRole('button', { name: /submit answer/i })).not.toBeInTheDocument()
  })

  it('starts a fresh run from the results screen', async () => {
    vi.mocked(oceanQuestApi.run).mockImplementation(async (id) =>
      id === 'run-2'
        ? run({ id: 'run-2', needsChallenge: false, challenge: challenge() })
        : run({
            status: 'PASSED',
            passed: true,
            finishedChallenges: 2,
            results: [challenge({ status: 'SOLVED', revealedFishCount: 1 })],
            needsChallenge: false,
          }),
    )
    vi.mocked(oceanQuestApi.start).mockResolvedValue(run({ id: 'run-2' }))
    renderApp('/games/ocean-quest/run/run-1')
    await userEvent.setup().click(await screen.findByRole('button', { name: /dive again/i }))
    expect(oceanQuestApi.start).toHaveBeenCalledWith('CORAL_FRONTIER')
    expect(await screen.findByRole('button', { name: /submit answer/i })).toBeInTheDocument()
  })

  it('shows a not-found screen for a run the player does not own', async () => {
    vi.mocked(oceanQuestApi.run).mockRejectedValue(
      httpError(404, { detail: 'Mission run was not found' }),
    )
    renderApp('/games/ocean-quest/run/someone-elses')
    expect(await screen.findByRole('heading', { name: /mission not found/i })).toBeInTheDocument()
    expect(screen.getByRole('link', { name: /back to missions/i })).toHaveAttribute(
      'href',
      '/games/ocean-quest',
    )
  })
})
