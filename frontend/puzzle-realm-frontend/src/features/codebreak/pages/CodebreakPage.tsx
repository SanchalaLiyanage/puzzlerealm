import { ArrowLeft, KeyRound } from 'lucide-react'
import { useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { toApiError } from '../../../api/httpClient'
import { Container } from '../../../components/layout/Container'
import { buttonStyles } from '../../../components/ui/buttonStyles'
import { EmptyState } from '../../../components/ui/EmptyState'
import { ErrorMessage } from '../../../components/ui/ErrorMessage'
import { LoadingSpinner } from '../../../components/ui/LoadingSpinner'
import { FishRescuePanel } from '../../fish-rescue/components/FishRescuePanel'
import type { RescueResult } from '../../fish-rescue/types'
import { GameHud } from '../../game-session/components/GameHud'
import { GameResultPanel } from '../../game-session/components/GameResultPanel'
import { useStartGame } from '../../game-session/hooks/useStartGame'
import { DigitTracker } from '../components/DigitTracker'
import { GuessHistory } from '../components/GuessHistory'
import { GuessPanel } from '../components/GuessPanel'
import { useCodebreakGame } from '../hooks/useCodebreakGame'
import { difficultyOptions } from '../types'

//What does this page do?
// “It is the presentation layer for the Codebreak game. It reads the session ID, uses a custom hook to obtain game state, and displays the appropriate components for playing, recovery or the result.”

export function CodebreakPage() {
  const { sessionId } = useParams<{ sessionId: string }>()
  if (!sessionId) return <NotFound />
  return <CodebreakGame key={sessionId} sessionId={sessionId} />
}

function NotFound() {
  return (
    <Container className="py-10">
      <EmptyState
        icon={KeyRound}
        title="Game not found"
        description="This game does not exist or belongs to another player."
        action={
          <Link to="/play" className={buttonStyles('primary', 'lg')}>
            Back to games
          </Link>
        }
      />
    </Container>
  )
}

function CodebreakGame({ sessionId }: { sessionId: string }) {

//Reads the session ID from the URL.
  const { session, round, history, phase, remainingMs, submit, timeout, retryTimeout, refresh } =
    useCodebreakGame(sessionId)
  const startGame = useStartGame()
  const [notice, setNotice] = useState<string | null>(null)

  if (session.isError) {
    return toApiError(session.error).status === 404 ? (
      <NotFound />
    ) : (
      <Container className="py-10">
        <ErrorMessage message={toApiError(session.error).message} />
        <button
          type="button"
          onClick={() => void session.refetch()}
          className={buttonStyles('outline', 'md', 'mt-4')}
        >
          Try again
        </button>
      </Container>
    )
  }

  if (!session.data || !round.data || phase === 'loading') {
    return (
      <div className="grid min-h-[60vh] place-items-center" role="status" aria-label="Loading game">
        {round.isError ? (
          <ErrorMessage message={toApiError(round.error).message} />
        ) : (
          <LoadingSpinner />
        )}
      </div>
    )
  }

  const game = session.data
  const roundData = round.data
  const guesses = history.data ?? []
  const attemptsLeft = Math.max(0, roundData.maxAttempts - roundData.attemptsUsed)
  const difficulty = difficultyOptions.find((o) => o.value === game.difficulty)
  const completion = guesses.find((g) => g.completion)?.completion ?? null

  const handleRescueSettled = (result?: RescueResult) => {
    if (result?.recoveryGranted)
      setNotice('Fish Rescue worked! You are back in the same puzzle with a fresh deadline.')
    void refresh()
  }

  return (
    <Container className="py-6 sm:py-8">
      <Link
        to="/play"
        className="inline-flex items-center gap-2 text-sm text-slate-300 transition hover:text-white"
      >
        <ArrowLeft className="size-4" aria-hidden="true" /> All games
      </Link>

      <header className="mt-3 flex flex-wrap items-end justify-between gap-3">
        <div>
          <p className="text-xs font-semibold uppercase tracking-[0.3em] text-sky-300">CODEBREAK</p>
          <h1 className="font-display text-3xl font-extrabold text-white">
            Crack the {roundData.codeLength}-digit code
          </h1>
        </div>
        {difficulty && (
          <p className="rounded-full border border-white/15 px-4 py-1.5 text-sm text-slate-200">
            {difficulty.label} · {roundData.maxAttempts} attempts
          </p>
        )}
      </header>

      <div className="mt-6">
        <GameHud
          remainingMs={remainingMs}
          attemptsLeft={attemptsLeft}
          maxAttempts={roundData.maxAttempts}
          lives={game.remainingLives}
          score={game.score}
          running={phase === 'playing'}
        />
      </div>

      {notice && phase === 'playing' && (
        <p
          role="status"
          className="mt-4 rounded-xl border border-emerald-400/30 bg-emerald-400/10 px-4 py-3 text-sm text-emerald-200"
        >
          {notice}
        </p>
      )}

      <div className="mt-6 grid gap-6 lg:grid-cols-[1.1fr_1fr]">
        <div>
          {phase === 'playing' && (
            <GuessPanel
              key={roundData.roundId}
              codeLength={roundData.codeLength}
              attemptsLeft={attemptsLeft}
              isSubmitting={submit.isPending}
              submitError={submit.error}
              lastGuess={guesses.at(-1)}
              onSubmit={(request) => submit.mutateAsync(request)}
            />
          )}

          {phase === 'timing-out' && (
            <section className="glass rounded-3xl p-8 text-center" role="status">
              <h2 className="font-display text-2xl font-bold text-white">Time’s up!</h2>
              <p className="mt-2 text-slate-300">Checking the result with the server…</p>
              {timeout.isError ? (
                <div className="mt-4 space-y-3">
                  <ErrorMessage message="Could not reach the server." />
                  <button
                    type="button"
                    onClick={retryTimeout}
                    className={buttonStyles('outline', 'md')}
                  >
                    Retry
                  </button>
                </div>
              ) : (
                <div className="mt-4 flex justify-center">
                  <LoadingSpinner />
                </div>
              )}
            </section>
          )}

          {phase === 'rescue' && (
            <FishRescuePanel
              sessionId={sessionId}
              recovery={game.recovery}
              onSettled={handleRescueSettled}
            />
          )}

          {(phase === 'won' || phase === 'lost') && (
            <GameResultPanel
              outcome={phase}
              winTitle="Code cracked!"
              winMessage={`You broke the code in ${roundData.attemptsUsed} ${roundData.attemptsUsed === 1 ? 'attempt' : 'attempts'}.`}
              lossMessage="The code stays secret this time. Start a new round and try again."
              completion={completion}
              playAgainPending={startGame.isPending}
              onPlayAgain={() =>
                startGame.mutate({ gameType: 'CODEBREAK', difficulty: game.difficulty })
              }
            />
          )}
          {startGame.isError && (
            <div className="mt-3">
              <ErrorMessage message={toApiError(startGame.error).message} />
            </div>
          )}
        </div>

        <div>
          <GuessHistory
            guesses={guesses}
            codeLength={roundData.codeLength}
            maxAttempts={roundData.maxAttempts}
          />
          <DigitTracker guesses={guesses} />
        </div>
      </div>
    </Container>
  )
}
