import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { AxiosError, type AxiosResponse } from 'axios'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { renderRoute } from '../../../test/renderWithProviders'
import { fishRescueApi } from '../../fish-rescue/api/fishRescueApi'
import { gameSessionApi } from '../../game-session/api/gameSessionApi'
import type { GameSession, RecoveryStatus } from '../../game-session/types'
import { codebreakApi } from '../api/codebreakApi'
import type { CodebreakGuess, CodebreakRound } from '../types'
import { CodebreakPage } from './CodebreakPage'

vi.mock('../api/codebreakApi')
vi.mock('../../game-session/api/gameSessionApi')
vi.mock('../../fish-rescue/api/fishRescueApi')

const SESSION_ID = 'session-1'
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
  gameType: 'CODEBREAK',
  difficulty: 'MEDIUM',
  status: 'ACTIVE',
  remainingLives: 3,
  score: 0,
  deadline: new Date(Date.now() + 120_000).toISOString(),
  recovery: noRecovery,
  ...over,
})

const round = (over: Partial<CodebreakRound> = {}): CodebreakRound => ({
  roundId: 'round-1',
  codeLength: 4,
  maxAttempts: 7,
  attemptsUsed: 0,
  status: 'ACTIVE',
  deadlineAt: new Date(Date.now() + 120_000).toISOString(),
  serverTime: new Date().toISOString(),
  ...over,
})

const guess = (over: Partial<CodebreakGuess> = {}): CodebreakGuess => ({
  requestId: 'req-1',
  guess: '1234',
  exactMatches: 1,
  misplacedMatches: 2,
  attemptNumber: 1,
  roundStatus: 'ACTIVE',
  createdAt: new Date().toISOString(),
  completion: null,
  ...over,
})

const httpError = (status: number, data: unknown = {}) =>
  new AxiosError('failed', String(status), undefined, undefined, { status, data } as AxiosResponse)

function open() {
  return renderRoute(<CodebreakPage />, {
    path: '/play/codebreak/:sessionId',
    url: `/play/codebreak/${SESSION_ID}`,
  })
}

async function typeCode(code: string, length = code.length) {
  const user = userEvent.setup()
  for (const [i, digit] of code.split('').entries()) {
    await user.type(screen.getByLabelText(`Digit ${i + 1} of ${length}`), digit)
  }
  return user
}

beforeEach(() => {
  vi.resetAllMocks()
  vi.mocked(gameSessionApi.get).mockResolvedValue(session())
  vi.mocked(codebreakApi.round).mockResolvedValue(round())
  vi.mocked(codebreakApi.history).mockResolvedValue([])
})

describe('CODEBREAK gameplay', () => {
  it('shows the difficulty rules, attempts, lives and a running timer', async () => {
    open()
    expect(
      await screen.findByRole('heading', { name: /crack the 4-digit code/i }),
    ).toBeInTheDocument()
    expect(screen.getByText(/medium · 7 attempts/i)).toBeInTheDocument()
    expect(screen.getByText('7 / 7')).toBeInTheDocument()
    expect(screen.getByText(/^0[12]:\d\d$/)).toBeInTheDocument()
    expect(screen.getAllByLabelText(/digit \d of 4/i)).toHaveLength(4)
  })

  it('submits a guess with a requestId and renders exact / misplaced feedback', async () => {
    vi.mocked(codebreakApi.submit).mockResolvedValue(
      guess({ guess: '0123', exactMatches: 2, misplacedMatches: 1 }),
    )
    open()
    await screen.findByRole('heading', { name: /crack the/i })
    vi.mocked(codebreakApi.history).mockResolvedValue([
      guess({ guess: '0123', exactMatches: 2, misplacedMatches: 1 }),
    ])
    vi.mocked(codebreakApi.round).mockResolvedValue(round({ attemptsUsed: 1 }))

    const user = await typeCode('0123')
    await user.click(screen.getByRole('button', { name: /submit guess/i }))

    await waitFor(() => expect(codebreakApi.submit).toHaveBeenCalledTimes(1))
    const [, request] = vi.mocked(codebreakApi.submit).mock.calls[0]
    expect(request.guess).toBe('0123') // leading zero preserved as text
    expect(request.requestId).toMatch(/[0-9a-f-]{36}/)

    const row = await screen.findByTestId('guess-row')
    expect(within(row).getByLabelText('2 exact')).toBeInTheDocument()
    expect(within(row).getByLabelText('1 misplaced')).toBeInTheDocument()
    expect(await screen.findByText('6 / 7')).toBeInTheDocument()
  })

  it('blocks incomplete or duplicate-digit guesses before calling the API', async () => {
    open()
    await screen.findByRole('heading', { name: /crack the/i })
    const user = await typeCode('112', 4)
    await user.click(screen.getByRole('button', { name: /submit guess/i }))
    expect(await screen.findByRole('alert')).toHaveTextContent(/all 4 digits/i)

    await user.type(screen.getByLabelText('Digit 4 of 4'), '1')
    await user.click(screen.getByRole('button', { name: /submit guess/i }))
    expect(await screen.findByRole('alert')).toHaveTextContent(/only once/i)
    expect(codebreakApi.submit).not.toHaveBeenCalled()
  })

  it('keeps the digits and explains the problem when the server rejects a guess', async () => {
    vi.mocked(codebreakApi.submit).mockRejectedValue(
      httpError(400, { detail: 'The request is invalid' }),
    )
    open()
    await screen.findByRole('heading', { name: /crack the/i })
    const user = await typeCode('1234')
    await user.click(screen.getByRole('button', { name: /submit guess/i }))
    expect(await screen.findByText(/guess 4 different digits/i)).toBeInTheDocument()
    expect(screen.getByLabelText('Digit 1 of 4')).toHaveValue('1')
  })

  it('reuses the same requestId when a failed submission is retried', async () => {
    vi.mocked(codebreakApi.submit).mockRejectedValueOnce(httpError(500)).mockResolvedValue(guess())
    open()
    await screen.findByRole('heading', { name: /crack the/i })
    const user = await typeCode('1234')
    await user.click(screen.getByRole('button', { name: /submit guess/i }))
    await screen.findByRole('alert')
    await user.click(screen.getByRole('button', { name: /submit guess/i }))
    await waitFor(() => expect(codebreakApi.submit).toHaveBeenCalledTimes(2))
    const [first, second] = vi.mocked(codebreakApi.submit).mock.calls
    expect(second[1].requestId).toBe(first[1].requestId)
  })

  it('shows the win screen with the server-calculated score breakdown', async () => {
    const completion = {
      roundId: 'round-1',
      roundStatus: 'SOLVED' as const,
      difficulty: 'MEDIUM' as const,
      attemptsUsed: 2,
      attemptsRemaining: 5,
      baseScore: 200,
      attemptBonus: 50,
      timeBonus: 90,
      totalEarnedScore: 340,
      sessionAccumulatedScore: 340,
      completedAt: new Date().toISOString(),
    }
    vi.mocked(gameSessionApi.get).mockResolvedValue(session({ status: 'COMPLETED', score: 340 }))
    vi.mocked(codebreakApi.round).mockResolvedValue(round({ status: 'SOLVED', attemptsUsed: 2 }))
    vi.mocked(codebreakApi.history).mockResolvedValue([
      guess({ roundStatus: 'SOLVED', exactMatches: 4, misplacedMatches: 0, completion }),
    ])
    open()
    expect(await screen.findByRole('heading', { name: /code cracked/i })).toBeInTheDocument()
    expect(screen.getByText('+200')).toBeInTheDocument()
    expect(screen.getByText('340', { selector: 'dd' })).toBeInTheDocument()
    expect(screen.getByRole('button', { name: /play again/i })).toBeInTheDocument()
    expect(screen.getByRole('link', { name: /change difficulty/i })).toHaveAttribute(
      'href',
      '/play',
    )
    expect(screen.queryByRole('button', { name: /submit guess/i })).not.toBeInTheDocument()
  })

  it('shows the loss screen when the game has ended and no recovery is possible', async () => {
    vi.mocked(gameSessionApi.get).mockResolvedValue(session({ status: 'FAILED' }))
    vi.mocked(codebreakApi.round).mockResolvedValue(round({ status: 'FAILED', attemptsUsed: 7 }))
    open()
    expect(await screen.findByRole('heading', { name: /round over/i })).toBeInTheDocument()
  })

  it('starts a new round at the same difficulty from the result screen', async () => {
    vi.mocked(gameSessionApi.get).mockResolvedValue(session({ status: 'FAILED' }))
    vi.mocked(codebreakApi.round).mockResolvedValue(round({ status: 'FAILED' }))
    vi.mocked(gameSessionApi.start).mockResolvedValue(session({ id: 'session-2' }))
    open()
    const user = userEvent.setup()
    await user.click(await screen.findByRole('button', { name: /play again/i }))
    await waitFor(() =>
      expect(gameSessionApi.start).toHaveBeenCalledWith({
        gameType: 'CODEBREAK',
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

  it('surfaces server errors while loading', async () => {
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

  it('asks the server to close the round at the deadline, then offers Fish Rescue only because the backend says so', async () => {
    vi.mocked(codebreakApi.round).mockResolvedValue(
      round({ deadlineAt: new Date(Date.now() + 700).toISOString() }),
    )
    vi.mocked(gameSessionApi.timeout).mockImplementation(async () => {
      vi.mocked(gameSessionApi.get).mockResolvedValue(
        session({ status: 'RECOVERY_PENDING', recovery: pendingRecovery }),
      )
      vi.mocked(codebreakApi.round).mockResolvedValue(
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
    expect(await screen.findByRole('button', { name: /submit guess/i })).toBeInTheDocument()
    expect(
      await screen.findByRole('heading', { name: /fish rescue/i }, { timeout: 4000 }),
    ).toBeInTheDocument()
    expect(gameSessionApi.timeout).toHaveBeenCalledTimes(1)
    expect(screen.getByRole('button', { name: /start fish rescue/i })).toBeEnabled()
    expect(screen.queryByRole('button', { name: /submit guess/i })).not.toBeInTheDocument()
  })

  it('plays Fish Rescue, then resumes the same puzzle with its history after a correct answer', async () => {
    const earlier = guess({ guess: '4321', exactMatches: 0, misplacedMatches: 4 })
    vi.mocked(gameSessionApi.get).mockResolvedValue(
      session({ status: 'RECOVERY_PENDING', recovery: pendingRecovery }),
    )
    vi.mocked(codebreakApi.round).mockResolvedValue(
      round({
        status: 'EXPIRED',
        attemptsUsed: 1,
        deadlineAt: new Date(Date.now() - 1000).toISOString(),
      }),
    )
    vi.mocked(codebreakApi.history).mockResolvedValue([earlier])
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
      vi.mocked(codebreakApi.round).mockResolvedValue(
        round({
          status: 'ACTIVE',
          attemptsUsed: 1,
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
    // Original progress stays visible while the rescue is offered.
    expect(await screen.findByTestId('guess-row')).toHaveTextContent('4321')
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
    expect(await screen.findByRole('button', { name: /submit guess/i })).toBeInTheDocument()
    expect(screen.getByText(/fish rescue worked/i)).toBeInTheDocument()
    expect(screen.getByTestId('guess-row')).toHaveTextContent('4321') // same puzzle, same history
  })

  it('ends the game when the fish count is wrong', async () => {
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
    vi.mocked(codebreakApi.round).mockResolvedValue(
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
      vi.mocked(codebreakApi.round).mockResolvedValue(
        round({ status: 'EXPIRED', deadlineAt: new Date(Date.now() - 1000).toISOString() }),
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
  })

  it('does not offer Fish Rescue when no recovery is available', async () => {
    vi.mocked(gameSessionApi.get).mockResolvedValue(
      session({ status: 'FAILED', recovery: { ...noRecovery, recoveriesRemaining: 0 } }),
    )
    vi.mocked(codebreakApi.round).mockResolvedValue(round({ status: 'FAILED' }))
    open()
    await screen.findByRole('heading', { name: /round over/i })
    expect(screen.queryByRole('heading', { name: /fish rescue/i })).not.toBeInTheDocument()
  })

  it('explains an unavailable fish service and lets the player retry', async () => {
    vi.mocked(gameSessionApi.get).mockResolvedValue(
      session({ status: 'RECOVERY_PENDING', recovery: pendingRecovery }),
    )
    vi.mocked(codebreakApi.round).mockResolvedValue(
      round({ status: 'EXPIRED', deadlineAt: new Date(Date.now() - 1000).toISOString() }),
    )
    vi.mocked(fishRescueApi.start).mockRejectedValue(
      httpError(503, { detail: 'Fish Rescue is temporarily unavailable' }),
    )
    open()
    const user = userEvent.setup()
    await user.click(await screen.findByRole('button', { name: /start fish rescue/i }))
    expect(await screen.findByText(/fish service is temporarily unavailable/i)).toBeInTheDocument()
    expect(screen.getByRole('button', { name: /start fish rescue/i })).toBeEnabled()
  })
})
