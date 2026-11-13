import { useMutation, useQuery } from '@tanstack/react-query'
import { Fish, LifeBuoy } from 'lucide-react'
import { useRef, useState, type FormEvent } from 'react'
import { Link } from 'react-router-dom'
import { toApiError } from '../../../api/httpClient'
import { buttonStyles } from '../../../components/ui/buttonStyles'
import { ErrorMessage } from '../../../components/ui/ErrorMessage'
import { LoadingSpinner } from '../../../components/ui/LoadingSpinner'
import { formatClock } from '../../game-session/logic/clock'
import { useCountdown } from '../../game-session/hooks/useCountdown'
import type { RecoveryStatus } from '../../game-session/types'
import { fishRescueApi } from '../api/fishRescueApi'
import type { RescueResult } from '../types'

interface FishRescuePanelProps {
  sessionId: string
  recovery: RecoveryStatus
  /** Called after any server-side change so the game can adopt the authoritative state. */
  onSettled: (result?: RescueResult) => void
}

/**
 * Second-chance mini game. All outcomes are decided by the backend: this component only
 * shows the challenge image and submits the counted number.
 */
export function FishRescuePanel({ sessionId, recovery, onSettled }: FishRescuePanelProps) {
  const [count, setCount] = useState('')
  const answerRequestId = useRef(crypto.randomUUID())

  const existing = useQuery({
    queryKey: ['fish-rescue', recovery.challengeId],
    queryFn: () => fishRescueApi.get(recovery.challengeId as string),
    enabled: Boolean(recovery.challengeId),
  })
  const start = useMutation({
    mutationFn: () => fishRescueApi.start(sessionId),
    onSuccess: () => onSettled(),
  })
  const challenge = existing.data ?? start.data

  const answer = useMutation({
    mutationFn: (fishCount: number) =>
      fishRescueApi.answer((challenge as { challengeId: string }).challengeId, {
        requestId: answerRequestId.current,
        fishCount,
      }),
    onSettled: (result) => onSettled(result),
  })

  const remainingMs = useCountdown(challenge?.expiresAt)
  const parsed = Number(count)
  const canSubmit = count !== '' && Number.isInteger(parsed) && parsed >= 0 && !answer.isPending

  const handleSubmit = (event: FormEvent) => {
    event.preventDefault()
    if (canSubmit) answer.mutate(parsed)
  }

  const header = (
    <>
      <LifeBuoy className="mx-auto size-10 text-cyan-300" aria-hidden="true" />
      <h2 className="mt-3 font-display text-2xl font-extrabold text-white">Fish Rescue</h2>
    </>
  )

  if (!challenge) {
    const preparing = recovery.reservationInProgress && !start.isPending
    return (
      <section
        aria-labelledby="rescue-heading"
        className="glass rounded-3xl border-cyan-400/30 p-8 text-center"
      >
        <div id="rescue-heading">{header}</div>
        <p className="mt-2 text-slate-300">
          The round ended, but you have a second chance. Count the fish correctly to continue the
          same puzzle with a fresh deadline
          {recovery.recoveriesRemaining > 0 ? '.' : ' (no rescues left).'}
        </p>
        {start.isError && (
          <div className="mt-4">
            <ErrorMessage message={rescueError(start.error)} />
          </div>
        )}
        {existing.isError && (
          <div className="mt-4">
            <ErrorMessage message="Could not load the rescue challenge." />
          </div>
        )}
        <div className="mt-6 flex flex-col justify-center gap-3 sm:flex-row">
          <button
            type="button"
            className={buttonStyles('primary', 'lg')}
            disabled={start.isPending || preparing || !recovery.available}
            onClick={() => start.mutate()}
          >
            {start.isPending ? <LoadingSpinner /> : <Fish className="size-5" aria-hidden="true" />}
            {start.isPending ? 'Fetching fish…' : preparing ? 'Preparing…' : 'Start Fish Rescue'}
          </button>
          <Link to="/play" className={buttonStyles('ghost', 'lg')}>
            Give up
          </Link>
        </div>
      </section>
    )
  }

  return (
    <section
      aria-labelledby="rescue-heading"
      className="glass rounded-3xl border-cyan-400/30 p-6 text-center sm:p-8"
    >
      <div id="rescue-heading">{header}</div>
      <p className="mt-2 text-slate-300">
        How many fish can you count? Answer correctly to resume your puzzle.
      </p>

      <div className="mx-auto mt-5 max-w-xl overflow-hidden rounded-2xl border border-white/10 bg-white p-2">
        <img
          src={challenge.imageUrl}
          alt="Illustration containing fish to count"
          referrerPolicy="no-referrer"
          className="mx-auto max-h-80 w-auto"
        />
      </div>

      <p className="mt-3 text-sm text-slate-400">
        Challenge expires in{' '}
        <span className="tabular-nums text-slate-200">{formatClock(remainingMs)}</span>
      </p>

      <form
        onSubmit={handleSubmit}
        className="mx-auto mt-5 flex max-w-sm flex-col gap-3 sm:flex-row"
        noValidate
      >
        <label htmlFor="fish-count" className="sr-only">
          Number of fish
        </label>
        <input
          id="fish-count"
          type="number"
          inputMode="numeric"
          min={0}
          value={count}
          onChange={(e) => setCount(e.target.value)}
          placeholder="Number of fish"
          disabled={answer.isPending || answer.isSuccess}
          className="h-12 w-full rounded-xl border border-white/25 bg-realm-950/70 px-4 text-center font-display text-xl font-bold text-white focus:border-gold-400 focus:outline-none focus:ring-2 focus:ring-gold-400/30"
        />
        <button
          type="submit"
          disabled={!canSubmit || answer.isSuccess}
          className={buttonStyles('primary', 'lg', 'shrink-0')}
        >
          {answer.isPending ? <LoadingSpinner /> : null} Submit
        </button>
      </form>

      {answer.isError && (
        <div className="mx-auto mt-4 max-w-sm">
          <ErrorMessage message={rescueError(answer.error)} />
        </div>
      )}
      {answer.data && !answer.data.correct && (
        <p role="status" className="mt-4 text-rose-200">
          That wasn’t right, so the rescue has ended.
        </p>
      )}
    </section>
  )
}

function rescueError(error: unknown) {
  const { status, message } = toApiError(error)
  if (status === 503)
    return 'The fish service is temporarily unavailable. Please try again in a moment.'
  if (status === 409) return 'This rescue is no longer available.'
  return message
}
