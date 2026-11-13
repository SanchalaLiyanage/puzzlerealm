import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useEffect, useRef, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { toApiError } from '../../../api/httpClient'
import { Container } from '../../../components/layout/Container'
import { buttonStyles } from '../../../components/ui/buttonStyles'
import { ErrorMessage } from '../../../components/ui/ErrorMessage'
import { LoadingSpinner } from '../../../components/ui/LoadingSpinner'
import { useCountdown } from '../../game-session/hooks/useCountdown'
import { oceanQuestApi } from '../api/oceanQuestApi'
import { OutcomeCard, PlayScreen, ResultsScreen, RunHeader } from '../components/RunScreens'
import { parseFishCount } from '../logic/answer'
import type { AnswerResult, ScoreBreakdown } from '../types'
import { runRoute } from '../logic/routes'

/** Keyed by run so that starting a new run always begins with fresh local state. */
export function OceanQuestRunPage() {
  const { runId = '' } = useParams()
  return <RunScreen key={runId} runId={runId} />
}

function RunScreen({ runId }: { runId: string }) {
  const queryClient = useQueryClient()
  const navigate = useNavigate()
  const key = ['ocean-quest', 'run', runId]

  // Outcomes already on record when the page opens (e.g. after a refresh) are not replayed as "just happened" screens.
  const [baseline, setBaseline] = useState<number | null>(null)
  const [dismissed, setDismissed] = useState<number | null>(null)
  const [value, setValue] = useState('')
  const [notice, setNotice] = useState<string | null>(null)
  const [formError, setFormError] = useState<string | null>(null)
  const [breakdown, setBreakdown] = useState<{
    challengeId: string
    breakdown: ScoreBreakdown
  } | null>(null)
  const pendingRequest = useRef<{ count: number; id: string } | null>(null)
  const requestedFor = useRef(-1)

  const runQuery = useQuery({
    queryKey: key,
    queryFn: async () => {
      const loaded = await oceanQuestApi.run(runId)
      setBaseline((current) => current ?? loaded.results.length)
      return loaded
    },
    retry: false,
  })
  const run = runQuery.data
  const setRun = (next: NonNullable<typeof run>) => queryClient.setQueryData(key, next)

  const seen = dismissed ?? baseline ?? 0
  const outcome = run && run.results.length > seen ? run.results[seen] : null

  const ensure = useMutation({
    mutationFn: () => oceanQuestApi.challenge(runId),
    onSuccess: setRun,
  })

  const wantsChallenge = Boolean(run && run.status === 'ACTIVE' && run.needsChallenge && !outcome)
  const finished = run?.finishedChallenges ?? 0
  const ensureMutate = ensure.mutate
  useEffect(() => {
    if (wantsChallenge && requestedFor.current !== finished) {
      requestedFor.current = finished
      ensureMutate()
    }
  }, [wantsChallenge, finished, ensureMutate])

  const challenge = run?.challenge ?? null
  const offset = run ? Date.parse(run.serverTime) - runQuery.dataUpdatedAt : 0
  const remainingMs = useCountdown(challenge?.deadlineAt, offset)
  const expired = Boolean(challenge) && remainingMs === 0

  // The server decides when time is up; once the local clock agrees, keep asking until it settles the challenge.
  const challengeId = challenge?.id
  useEffect(() => {
    if (!expired) return
    const refresh = () => queryClient.invalidateQueries({ queryKey: ['ocean-quest', 'run', runId] })
    refresh()
    const id = window.setInterval(refresh, 2000)
    return () => window.clearInterval(id)
  }, [expired, challengeId, queryClient, runId])

  const answer = useMutation({
    mutationFn: ({ id, count, requestId }: { id: string; count: number; requestId: string }) =>
      oceanQuestApi.answer(runId, id, { requestId, fishCount: count }),
    onSuccess: (result: AnswerResult, variables) => {
      pendingRequest.current = null
      setValue('')
      setFormError(null)
      setRun(result.run)
      if (result.breakdown) setBreakdown({ challengeId: variables.id, breakdown: result.breakdown })
      setNotice(
        result.challengeStatus === 'ACTIVE' && !result.correct
          ? `Not quite. ${result.attemptsRemaining} ${result.attemptsRemaining === 1 ? 'try' : 'tries'} left.`
          : null,
      )
    },
    onError: (error) => {
      const problem = toApiError(error)
      setNotice(null)
      if (problem.status === 409) {
        pendingRequest.current = null
        setFormError('That picture has already been settled. Syncing with the server…')
        queryClient.invalidateQueries({ queryKey: key })
      } else if (problem.status === undefined) {
        // Keep the same requestId so a retry can never be counted twice.
        setFormError('Cannot reach the server. Your answer is kept; submit again to retry.')
      } else {
        setFormError(
          problem.status === 400 ? 'Enter a whole number between 0 and 999.' : problem.message,
        )
      }
    },
  })

  const playAgain = useMutation({
    mutationFn: () => oceanQuestApi.start(run?.missionCode ?? ''),
    onSuccess: (next) => navigate(runRoute(next.id)),
  })

  function submit() {
    if (!challenge) return
    const parsed = parseFishCount(value)
    if (parsed.value === null) {
      setFormError(parsed.message)
      return
    }
    setFormError(null)
    if (pendingRequest.current?.count !== parsed.value)
      pendingRequest.current = { count: parsed.value, id: crypto.randomUUID() }
    answer.mutate({ id: challenge.id, count: parsed.value, requestId: pendingRequest.current.id })
  }

  if (runQuery.isLoading) {
    return (
      <Container className="py-24 text-center">
        <p
          role="status"
          aria-label="Loading mission"
          className="inline-flex items-center gap-3 text-slate-300"
        >
          <LoadingSpinner /> Preparing your dive…
        </p>
      </Container>
    )
  }

  if (runQuery.isError || !run) {
    const notFound = toApiError(runQuery.error).status === 404
    return (
      <Container className="py-16">
        <div className="mx-auto max-w-lg space-y-4 text-center">
          <h1 className="font-display text-3xl font-bold text-white">
            {notFound ? 'Mission not found' : 'Something went wrong'}
          </h1>
          <ErrorMessage
            message={
              notFound
                ? 'This mission does not exist or belongs to another player.'
                : toApiError(runQuery.error).message
            }
          />
          <div className="flex justify-center gap-3">
            {!notFound && (
              <button
                type="button"
                className={buttonStyles('outline', 'md')}
                onClick={() => runQuery.refetch()}
              >
                Try again
              </button>
            )}
            <Link to="/games/ocean-quest" className={buttonStyles('primary', 'md')}>
              Back to missions
            </Link>
          </div>
        </div>
      </Container>
    )
  }

  const lastOne = run.status !== 'ACTIVE' && seen + 1 >= run.results.length

  return (
    <Container className="py-10 sm:py-14">
      <RunHeader run={run} />

      {outcome ? (
        <OutcomeCard
          challenge={outcome}
          breakdown={breakdown?.challengeId === outcome.id ? breakdown.breakdown : null}
          lastOne={lastOne}
          onContinue={() => {
            setNotice(null)
            setDismissed(seen + 1)
          }}
        />
      ) : run.status !== 'ACTIVE' ? (
        <ResultsScreen
          run={run}
          starting={playAgain.isPending}
          startError={playAgain.isError ? toApiError(playAgain.error).message : null}
          onPlayAgain={() => playAgain.mutate()}
        />
      ) : challenge ? (
        <PlayScreen
          run={run}
          challenge={challenge}
          remainingMs={remainingMs}
          notice={notice}
          error={formError}
          pending={answer.isPending}
          value={value}
          onValue={(v) => {
            setValue(v)
            setFormError(null)
          }}
          onSubmit={submit}
        />
      ) : (
        <div className="mt-16 text-center">
          {ensure.isError ? (
            <div className="mx-auto max-w-md space-y-4">
              <ErrorMessage
                message={
                  toApiError(ensure.error).status === 503
                    ? 'The fish-counting service is not answering right now. Your mission is safe; try again in a moment.'
                    : toApiError(ensure.error).message
                }
              />
              <button
                type="button"
                className={buttonStyles('primary', 'md')}
                onClick={() => ensure.mutate()}
              >
                Try again
              </button>
            </div>
          ) : (
            <p
              role="status"
              aria-label="Fetching picture"
              className="inline-flex items-center gap-3 text-slate-300"
            >
              <LoadingSpinner /> Casting the net…
            </p>
          )}
        </div>
      )}
    </Container>
  )
}
