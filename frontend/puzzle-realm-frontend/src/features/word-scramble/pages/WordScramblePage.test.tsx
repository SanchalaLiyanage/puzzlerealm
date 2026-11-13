import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { AxiosError, type AxiosResponse } from 'axios'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { renderRoute } from '../../../test/renderWithProviders'
import { fishRescueApi } from '../../fish-rescue/api/fishRescueApi'
import { gameSessionApi } from '../../game-session/api/gameSessionApi'
import type { GameSession, RecoveryStatus } from '../../game-session/types'
import { wordScrambleApi } from '../api/wordScrambleApi'
import type { WordScrambleAttempt, WordScrambleCompletion, WordScrambleRound } from '../types'
import { WordScramblePage } from './WordScramblePage'

vi.mock('../api/wordScrambleApi')
vi.mock('../../game-session/api/gameSessionApi')
vi.mock('../../fish-rescue/api/fishRescueApi')

const SESSION_ID = 'ws-session-1'
const noRecovery: RecoveryStatus = {
  available: false,
  sourceRoundId: null,
  recoveriesUsed: 0,
  recoveriesRemaining: 1,
  challengeId: null,
  challengeStatus: null,
  reservationInProgress: false,
}

const session = (over: Partial<GameSession> = {}): GameSession => ({
  id: SESSION_ID,
  gameType: 'WORD_SCRAMBLE',
  difficulty: 'MEDIUM',
  status: 'ACTIVE',
  remainingLives: 3,
  score: 0,
  deadline: new Date(Date.now() + 90_000).toISOString(),
  recovery: noRecovery,
  ...over,
})

const round = (over: Partial<WordScrambleRound> = {}): WordScrambleRound => ({
  roundId: 'round-1',
  scrambledLetters: 'nabana',
  wordLength: 6,
  difficulty: 'MEDIUM',
  maxAttempts: 4,
  attemptsUsed: 0,
  remainingAttempts: 4,
  status: 'ACTIVE',
  deadlineAt: new Date(Date.now() + 90_000).toISOString(),
  serverTime: new Date().toISOString(),
  ...over,
})

const attempt = (over: Partial<WordScrambleAttempt> = {}): WordScrambleAttempt => ({
  attemptId: 'a-1',
  requestId: 'req-1',
  attemptNumber: 1,
  submittedAnswer: 'bananb',
  correct: false,
  remainingAttempts: 3,
  roundStatus: 'ACTIVE',
  createdAt: new Date().toISOString(),
  ...over,
})

const completion: WordScrambleCompletion = {
  roundId: 'round-1',
  difficulty: 'MEDIUM',
  attemptsUsed: 2,
  attemptsRemaining: 2,
  baseScore: 200,
  attemptBonus: 20,
  timeBonus: 70,
  totalEarnedScore: 290,
  sessionAccumulatedScore: 290,
  completedAt: new Date().toISOString(),
}

const httpError = (status: number, data: unknown = {}) =>
  new AxiosError('failed', String(status), undefined, undefined, { status, data } as AxiosResponse)

function open() {
  return renderRoute(<WordScramblePage />, {
    path: '/play/word-scramble/:sessionId',
    url: `/play/word-scramble/${SESSION_ID}`,
  })
}

beforeEach(() => {
  vi.resetAllMocks()
  vi.mocked(gameSessionApi.get).mockResolvedValue(session())
  vi.mocked(wordScrambleApi.round).mockResolvedValue(round())
  vi.mocked(wordScrambleApi.attempts).mockResolvedValue([])
})

describe('Word Scramble gameplay', () => {
  it('loads the puzzle: scrambled tiles, rules, attempts, lives and a running timer', async () => {
    open()
    expect(
      await screen.findByRole('heading', { name: /find the 6-letter word/i }),
    ).toBeInTheDocument()
    expect(screen.getByText(/medium · 4 attempts/i)).toBeInTheDocument()
    expect(screen.getByText('4 / 4')).toBeInTheDocument()
    expect(screen.getByText(/^01:[23]\d$|^01:30$/)).toBeInTheDocument()
    const tiles = within(screen.getByRole('list', { name: /scrambled letters/i })).getAllByRole(
      'button',
    )
    expect(tiles.map((t) => t.textContent)).toEqual(['n', 'a', 'b', 'a', 'n', 'a'])
    expect(screen.getByLabelText(/your answer/i)).toBeInTheDocument()
  })

  it('shows a loading state until the server responds', () => {
    vi.mocked(gameSessionApi.get).mockReturnValue(new Promise(() => undefined))
    open()
    expect(screen.getByRole('status', { name: /loading game/i })).toBeInTheDocument()
  })

  it('builds the answer from tiles, then submits it with a requestId', async () => {
    vi.mocked(wordScrambleApi.submit).mockResolvedValue({
      requestId: 'x',
      submittedAnswer: 'banana',
      correct: false,
      attemptNumber: 1,
      attemptsRemaining: 3,
      roundStatus: 'ACTIVE',
      createdAt: new Date().toISOString(),
    })
    open()
    const user = userEvent.setup()
    await screen.findByRole('heading', { name: /find the/i })
    for (const letter of ['b', 'a', 'n', 'a', 'n', 'a']) {
      const free = screen
        .getAllByRole('button', { name: `Letter ${letter.toUpperCase()}` })
        .find((b) => !(b as HTMLButtonElement).disabled)
      await user.click(free as HTMLElement)
    }
    expect(screen.getByLabelText(/your answer/i)).toHaveValue('banana')

    vi.mocked(wordScrambleApi.attempts).mockResolvedValue([attempt({ submittedAnswer: 'banana' })])
    vi.mocked(wordScrambleApi.round).mockResolvedValue(
      round({ attemptsUsed: 1, remainingAttempts: 3 }),
    )
    await user.click(screen.getByRole('button', { name: /submit answer/i }))

    await waitFor(() => expect(wordScrambleApi.submit).toHaveBeenCalledTimes(1))
    const [sessionId, request] = vi.mocked(wordScrambleApi.submit).mock.calls[0]
    expect(sessionId).toBe(SESSION_ID)
    expect(request.answer).toBe('banana')
    expect(request.requestId).toMatch(/[0-9a-f-]{36}/)
    expect(await screen.findByTestId('attempt-row')).toHaveTextContent(/not it/i)
    expect(await screen.findByText('3 / 4')).toBeInTheDocument()
    expect(screen.getByLabelText(/your answer/i)).toHaveValue('') // cleared for the next try
  })

  it('accepts typed input but ignores letters that are not in the puzzle', async () => {
    open()
    const user = userEvent.setup()
    await user.type(await screen.findByLabelText(/your answer/i), 'bxz9ana')
    expect(screen.getByLabelText(/your answer/i)).toHaveValue('bana')
  })

  it('supports undo and clear', async () => {
    open()
    const user = userEvent.setup()
    await user.type(await screen.findByLabelText(/your answer/i), 'ban')
    await user.click(screen.getByRole('button', { name: /delete last letter/i }))
    expect(screen.getByLabelText(/your answer/i)).toHaveValue('ba')
    await user.click(screen.getByRole('button', { name: /clear/i }))
    expect(screen.getByLabelText(/your answer/i)).toHaveValue('')
  })

  it('blocks an incomplete answer before calling the API', async () => {
    open()
    const user = userEvent.setup()
    await user.type(await screen.findByLabelText(/your answer/i), 'ban')
    await user.click(screen.getByRole('button', { name: /submit answer/i }))
    expect(await screen.findByRole('alert')).toHaveTextContent(/all 6 letters/i)
    expect(wordScrambleApi.submit).not.toHaveBeenCalled()
  })

  it('shows feedback for a wrong answer', async () => {
    vi.mocked(wordScrambleApi.attempts).mockResolvedValue([attempt({ submittedAnswer: 'bananb' })])
    vi.mocked(wordScrambleApi.round).mockResolvedValue(
      round({ attemptsUsed: 1, remainingAttempts: 3 }),
    )
    open()
    expect(
      await screen.findByText(/“BANANB” is not the word\. 3 attempts left\./),
    ).toBeInTheDocument()
    expect(screen.getByTestId('attempt-row')).toHaveTextContent('1')
  })

  it('keeps the answer and explains the problem when the server rejects it', async () => {
    vi.mocked(wordScrambleApi.submit).mockRejectedValue(
      httpError(400, { detail: 'The request is invalid' }),
    )
    open()
    const user = userEvent.setup()
    await user.type(await screen.findByLabelText(/your answer/i), 'banana')
    await user.click(screen.getByRole('button', { name: /submit answer/i }))
    expect(await screen.findByText(/enter 6 letters/i)).toBeInTheDocument()
    expect(screen.getByLabelText(/your answer/i)).toHaveValue('banana')
  })

  it('reports a network failure and reuses the same requestId on retry', async () => {
    vi.mocked(wordScrambleApi.submit)
      .mockRejectedValueOnce(new AxiosError('Network Error'))
      .mockResolvedValue({
        requestId: 'x',
        submittedAnswer: 'banana',
        correct: false,
        attemptNumber: 1,
        attemptsRemaining: 3,
        roundStatus: 'ACTIVE',
        createdAt: new Date().toISOString(),
      })
    open()
    const user = userEvent.setup()
    await user.type(await screen.findByLabelText(/your answer/i), 'banana')
    await user.click(screen.getByRole('button', { name: /submit answer/i }))
    expect(await screen.findByText(/cannot reach the server/i)).toBeInTheDocument()
    await user.click(screen.getByRole('button', { name: /submit answer/i }))
    await waitFor(() => expect(wordScrambleApi.submit).toHaveBeenCalledTimes(2))
    const [first, second] = vi.mocked(wordScrambleApi.submit).mock.calls
    expect(second[1].requestId).toBe(first[1].requestId)
  })

  it('syncs with the server when it reports the round already ended (409)', async () => {
    vi.mocked(wordScrambleApi.submit).mockRejectedValue(
      httpError(409, { detail: 'Round has expired' }),
    )
    open()
    const user = userEvent.setup()
    await user.type(await screen.findByLabelText(/your answer/i), 'banana')
    vi.mocked(wordScrambleApi.round).mockClear()
    await user.click(screen.getByRole('button', { name: /submit answer/i }))
    await waitFor(() => expect(wordScrambleApi.round).toHaveBeenCalled())
  })

  it('restores the puzzle and earlier attempts after a page refresh', async () => {
    vi.mocked(wordScrambleApi.round).mockResolvedValue(
      round({ attemptsUsed: 2, remainingAttempts: 2 }),
    )
    vi.mocked(wordScrambleApi.attempts).mockResolvedValue([
      attempt({ requestId: 'r1', attemptNumber: 1, submittedAnswer: 'bananb' }),
      attempt({ requestId: 'r2', attemptNumber: 2, submittedAnswer: 'abanan' }),
    ])
    open()
    const rows = await screen.findAllByTestId('attempt-row')
    expect(rows).toHaveLength(2)
    expect(within(rows[1]).getByLabelText('Answer abanan')).toBeInTheDocument()
    expect(screen.getByText('2 / 4')).toBeInTheDocument()
  })

  it('shows the win screen with the server-calculated breakdown and the word', async () => {
    vi.mocked(gameSessionApi.get).mockResolvedValue(session({ status: 'COMPLETED', score: 290 }))
    vi.mocked(wordScrambleApi.round).mockResolvedValue(
      round({
        status: 'SOLVED',
        attemptsUsed: 2,
        remainingAttempts: 2,
        revealedAnswer: 'banana',
        completion,
      }),
    )
    open()
    expect(await screen.findByRole('heading', { name: /word unscrambled/i })).toBeInTheDocument()
    expect(screen.getByText('+200')).toBeInTheDocument()
    expect(screen.getByText('290', { selector: 'dd' })).toBeInTheDocument()
    expect(screen.getByText('banana')).toBeInTheDocument()
    expect(screen.getByRole('link', { name: /change difficulty/i })).toHaveAttribute(
      'href',
      '/play',
    )
    expect(screen.getByRole('link', { name: /dashboard/i })).toHaveAttribute('href', '/dashboard')
    expect(screen.queryByRole('button', { name: /submit answer/i })).not.toBeInTheDocument()
  })

  it('shows the loss screen with the revealed word and restarts at the same difficulty', async () => {
    vi.mocked(gameSessionApi.get).mockResolvedValue(session({ status: 'FAILED' }))
    vi.mocked(wordScrambleApi.round).mockResolvedValue(
      round({ status: 'FAILED', attemptsUsed: 4, remainingAttempts: 0, revealedAnswer: 'banana' }),
    )
    vi.mocked(gameSessionApi.start).mockResolvedValue(session({ id: 'ws-2' }))
    open()
    expect(await screen.findByRole('heading', { name: /round over/i })).toBeInTheDocument()
    expect(screen.getByText('banana')).toBeInTheDocument()
    await userEvent.setup().click(screen.getByRole('button', { name: /play again/i }))
    await waitFor(() =>
      expect(gameSessionApi.start).toHaveBeenCalledWith({
        gameType: 'WORD_SCRAMBLE',
        difficulty: 'MEDIUM',
      }),
    )
  })

  it('shows a not-found screen for sessions the player does not own', async () => {
    vi.mocked(gameSessionApi.get).mockRejectedValue(
      httpError(404, { detail: 'Game session was not found' }),
    )
    open()
    expect(await screen.findByRole('heading', { name: /game not found/i })).toBeInTheDocument()
  })

  it('surfaces server errors while loading and lets the player retry', async () => {
    vi.mocked(gameSessionApi.get).mockRejectedValue(httpError(500))
    open()
    expect(await screen.findByRole('alert')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: /try again/i })).toBeInTheDocument()
  })
})

describe('timeout and Fish Rescue recovery', () => {
  const pendingRecovery: RecoveryStatus = {
    ...noRecovery,
    available: true,
    sourceRoundId: 'round-1',
  }

  it('asks the server to close the round exactly once at the deadline, then opens the rescue dialog because the backend says so', async () => {
    vi.mocked(wordScrambleApi.round).mockResolvedValue(
      round({ deadlineAt: new Date(Date.now() + 700).toISOString() }),
    )
    vi.mocked(gameSessionApi.timeout).mockImplementation(async () => {
      vi.mocked(gameSessionApi.get).mockResolvedValue(
        session({ status: 'RECOVERY_PENDING', recovery: pendingRecovery }),
      )
      vi.mocked(wordScrambleApi.round).mockResolvedValue(
        round({ status: 'EXPIRED', deadlineAt: new Date(Date.now() - 1).toISOString() }),
      )
      return {
        sessionStatus: 'RECOVERY_PENDING',
        roundStatus: 'EXPIRED',
        livesRemaining: 2,
        deadlineAt: new Date().toISOString(),
        serverTime: new Date().toISOString(),
        recoveryAvailable: true,
      }
    })
    open()
    expect(await screen.findByRole('button', { name: /submit answer/i })).toBeInTheDocument()
    expect(
      await screen.findByRole('dialog', { name: /fish rescue/i }, { timeout: 4000 }),
    ).toBeInTheDocument()
    expect(gameSessionApi.timeout).toHaveBeenCalledTimes(1)
    expect(screen.getByRole('button', { name: /start fish rescue/i })).toBeEnabled()
    expect(screen.queryByRole('button', { name: /submit answer/i })).not.toBeInTheDocument()
  })

  it('offers the rescue after attempts run out and, once it is won, resumes the same puzzle with extra attempts', async () => {
    const used = Array.from({ length: 4 }, (_, i) =>
      attempt({ requestId: `r${i}`, attemptNumber: i + 1, submittedAnswer: 'bananb' }),
    )
    vi.mocked(gameSessionApi.get).mockResolvedValue(
      session({ status: 'RECOVERY_PENDING', recovery: pendingRecovery }),
    )
    vi.mocked(wordScrambleApi.round).mockResolvedValue(
      round({
        status: 'EXPIRED',
        attemptsUsed: 4,
        remainingAttempts: 0,
        deadlineAt: new Date(Date.now() - 1000).toISOString(),
      }),
    )
    vi.mocked(wordScrambleApi.attempts).mockResolvedValue(used)
    vi.mocked(fishRescueApi.start).mockImplementation(async () => {
      vi.mocked(gameSessionApi.get).mockResolvedValue(
        session({
          status: 'RECOVERY_PENDING',
          recovery: {
            ...pendingRecovery,
            available: false,
            challengeId: 'ch-1',
            challengeStatus: 'ACTIVE',
          },
        }),
      )
      return {
        challengeId: 'ch-1',
        imageUrl: 'https://example.test/fish.png',
        status: 'ACTIVE',
        expiresAt: new Date(Date.now() + 60_000).toISOString(),
      }
    })
    vi.mocked(fishRescueApi.get).mockResolvedValue({
      challengeId: 'ch-1',
      imageUrl: 'https://example.test/fish.png',
      status: 'ACTIVE',
      expiresAt: new Date(Date.now() + 60_000).toISOString(),
    })
    vi.mocked(fishRescueApi.answer).mockImplementation(async () => {
      vi.mocked(gameSessionApi.get).mockResolvedValue(
        session({
          status: 'ACTIVE',
          recovery: {
            ...noRecovery,
            recoveriesUsed: 1,
            recoveriesRemaining: 0,
            challengeId: 'ch-1',
            challengeStatus: 'COMPLETED',
          },
        }),
      )
      vi.mocked(wordScrambleApi.round).mockResolvedValue(
        round({
          status: 'ACTIVE',
          maxAttempts: 6,
          attemptsUsed: 4,
          remainingAttempts: 2,
          deadlineAt: new Date(Date.now() + 45_000).toISOString(),
        }),
      )
      return {
        correct: true,
        status: 'COMPLETED',
        recoveryGranted: true,
        newDeadlineAt: new Date(Date.now() + 45_000).toISOString(),
        recoveriesRemaining: 0,
      }
    })

    open()
    const user = userEvent.setup()
    expect(await screen.findByText(/out of attempts/i)).toBeInTheDocument()
    expect(await screen.findAllByTestId('attempt-row')).toHaveLength(4) // progress stays visible behind the dialog
    await user.click(await screen.findByRole('button', { name: /start fish rescue/i }))
    expect(await screen.findByAltText(/fish to count/i)).toHaveAttribute(
      'src',
      'https://example.test/fish.png',
    )
    await user.type(screen.getByLabelText(/number of fish/i), '4')
    await user.click(screen.getByRole('button', { name: /^submit$/i }))

    await waitFor(() =>
      expect(fishRescueApi.answer).toHaveBeenCalledWith(
        'ch-1',
        expect.objectContaining({ fishCount: 4 }),
      ),
    )
    expect(await screen.findByRole('button', { name: /submit answer/i })).toBeInTheDocument()
    expect(screen.getByText(/fish rescue worked/i)).toBeInTheDocument()
    expect(screen.getByText('2 / 6')).toBeInTheDocument()
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
    expect(screen.getAllByTestId('attempt-row')).toHaveLength(4)
    expect(screen.getAllByRole('button', { name: /^Letter/ })).toHaveLength(6) // same scramble as before
  })

  it('ends the game and reveals the word when the fish count is wrong', async () => {
    vi.mocked(gameSessionApi.get).mockResolvedValue(
      session({
        status: 'RECOVERY_PENDING',
        recovery: {
          ...pendingRecovery,
          available: false,
          challengeId: 'ch-1',
          challengeStatus: 'ACTIVE',
        },
      }),
    )
    vi.mocked(wordScrambleApi.round).mockResolvedValue(
      round({ status: 'EXPIRED', deadlineAt: new Date(Date.now() - 1000).toISOString() }),
    )
    vi.mocked(fishRescueApi.get).mockResolvedValue({
      challengeId: 'ch-1',
      imageUrl: 'https://example.test/fish.png',
      status: 'ACTIVE',
      expiresAt: new Date(Date.now() + 60_000).toISOString(),
    })
    vi.mocked(fishRescueApi.answer).mockImplementation(async () => {
      vi.mocked(gameSessionApi.get).mockResolvedValue(
        session({
          status: 'FAILED',
          recovery: { ...noRecovery, challengeId: 'ch-1', challengeStatus: 'FAILED' },
        }),
      )
      vi.mocked(wordScrambleApi.round).mockResolvedValue(
        round({
          status: 'FAILED',
          revealedAnswer: 'banana',
          deadlineAt: new Date(Date.now() - 1000).toISOString(),
        }),
      )
      return {
        correct: false,
        status: 'FAILED',
        recoveryGranted: false,
        newDeadlineAt: null,
        recoveriesRemaining: null,
      }
    })
    open()
    const user = userEvent.setup()
    await user.type(await screen.findByLabelText(/number of fish/i), '9')
    await user.click(screen.getByRole('button', { name: /^submit$/i }))
    expect(await screen.findByRole('heading', { name: /round over/i })).toBeInTheDocument()
    expect(screen.getByText('banana')).toBeInTheDocument()
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
  })

  it('never opens Fish Rescue when the backend reports no recovery', async () => {
    vi.mocked(gameSessionApi.get).mockResolvedValue(
      session({ status: 'FAILED', recovery: { ...noRecovery, recoveriesRemaining: 0 } }),
    )
    vi.mocked(wordScrambleApi.round).mockResolvedValue(
      round({ status: 'FAILED', revealedAnswer: 'banana' }),
    )
    open()
    await screen.findByRole('heading', { name: /round over/i })
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
  })

  it('explains an unavailable fish service and lets the player retry', async () => {
    vi.mocked(gameSessionApi.get).mockResolvedValue(
      session({ status: 'RECOVERY_PENDING', recovery: pendingRecovery }),
    )
    vi.mocked(wordScrambleApi.round).mockResolvedValue(
      round({ status: 'EXPIRED', deadlineAt: new Date(Date.now() - 1000).toISOString() }),
    )
    vi.mocked(fishRescueApi.start).mockRejectedValue(
      httpError(503, { detail: 'Fish Rescue is temporarily unavailable' }),
    )
    open()
    await userEvent.setup().click(await screen.findByRole('button', { name: /start fish rescue/i }))
    expect(await screen.findByText(/fish service is temporarily unavailable/i)).toBeInTheDocument()
    expect(screen.getByRole('button', { name: /start fish rescue/i })).toBeEnabled()
  })
})
