import { useMutation, useQuery } from '@tanstack/react-query'
import { Eye, Hourglass, Layers } from 'lucide-react'
import { useNavigate } from 'react-router-dom'
import { toApiError } from '../../../api/httpClient'
import { Container } from '../../../components/layout/Container'
import { buttonStyles } from '../../../components/ui/buttonStyles'
import { ErrorMessage } from '../../../components/ui/ErrorMessage'
import { LoadingSpinner } from '../../../components/ui/LoadingSpinner'
import { PageIntro } from '../../../components/ui/PageIntro'
import fishArt from '../../../assets/landing/art-fish.jpg'
import { oceanQuestApi } from '../api/oceanQuestApi'
import { runRoute } from '../logic/routes'
import { MissionCard } from '../components/MissionCard'
import {
  AchievementsPanel,
  HistoryPanel,
  LeaderboardPanel,
  StatsPanel,
} from '../components/ProgressPanels'
import type { Mission } from '../types'

const steps = [
  {
    icon: Eye,
    title: 'Study the picture',
    text: 'Each challenge is a live image from the Fish API. Count the fish carefully.',
  },
  {
    icon: Hourglass,
    title: 'Beat the clock',
    text: 'The server owns every deadline. Faster, cleaner answers earn more points.',
  },
  { icon: Layers, title: 'Dive deeper', text: 'Clear a mission to unlock the next, deeper one.' },
]

export function OceanQuestPage() {
  const navigate = useNavigate()
  const missions = useQuery({
    queryKey: ['ocean-quest', 'missions'],
    queryFn: oceanQuestApi.missions,
  })
  const stats = useQuery({ queryKey: ['ocean-quest', 'stats'], queryFn: oceanQuestApi.stats })
  const history = useQuery({
    queryKey: ['ocean-quest', 'history'],
    queryFn: () => oceanQuestApi.history(),
  })
  const start = useMutation({
    mutationFn: (mission: Mission) => oceanQuestApi.start(mission.code),
    onSuccess: (run) => navigate(runRoute(run.id)),
  })

  return (
    <Container className="py-10 sm:py-14">
      <section className="relative isolate overflow-hidden rounded-3xl border border-cyan-400/30 bg-linear-to-br from-[#0a3f52] via-[#08293a] to-[#06121f] px-6 py-10 sm:px-10 sm:py-14">
        <img
          src={fishArt}
          alt=""
          aria-hidden="true"
          className="pointer-events-none absolute inset-y-0 right-0 -z-10 hidden h-full w-1/2 object-cover object-left opacity-70 [mask-image:linear-gradient(to_right,transparent,black_60%)] md:block"
        />
        <PageIntro
          eyebrow="Ocean Quest"
          title="Count the fish. Reach the abyss."
          description="Three dives, each deeper and less forgiving than the last. Every picture comes straight from the external Fish API, and every point is scored by the server."
        />
      </section>

      <ol className="mt-8 grid gap-4 md:grid-cols-3" aria-label="How it works">
        {steps.map(({ icon: Icon, title, text }, i) => (
          <li key={title} className="glass flex gap-4 rounded-2xl p-5">
            <span className="grid size-10 shrink-0 place-items-center rounded-xl bg-gold-400/10 text-gold-400 ring-1 ring-gold-400/30">
              <Icon className="size-5" aria-hidden="true" />
            </span>
            <div>
              <p className="font-semibold text-white">
                {i + 1}. {title}
              </p>
              <p className="mt-1 text-sm text-slate-300">{text}</p>
            </div>
          </li>
        ))}
      </ol>

      <section aria-labelledby="missions-heading" className="mt-12">
        <h2
          id="missions-heading"
          className="mb-5 flex items-center gap-4 font-display text-2xl font-bold text-white"
        >
          Choose your dive <span className="h-0.5 w-12 rounded bg-gold-400" aria-hidden="true" />
        </h2>
        {start.isError && (
          <div className="mb-4">
            <ErrorMessage message={toApiError(start.error).message} />
          </div>
        )}
        {missions.isLoading && (
          <p role="status" className="flex items-center gap-3 text-slate-300">
            <LoadingSpinner /> Charting the waters…
          </p>
        )}
        {missions.isError && (
          <div className="space-y-3">
            <ErrorMessage message={toApiError(missions.error).message} />
            <button
              type="button"
              className={buttonStyles('outline', 'md')}
              onClick={() => missions.refetch()}
            >
              Try again
            </button>
          </div>
        )}
        {missions.data && (
          <div className="grid gap-6 lg:grid-cols-3">
            {missions.data.map((mission) => (
              <MissionCard
                key={mission.code}
                mission={mission}
                pending={start.isPending}
                onStart={(m) =>
                  m.activeRunId ? navigate(runRoute(m.activeRunId)) : start.mutate(m)
                }
              />
            ))}
          </div>
        )}
      </section>

      {missions.data && (
        <div className="mt-12 grid gap-6 lg:grid-cols-2">
          {stats.data ? (
            <StatsPanel stats={stats.data} />
          ) : (
            <div className="glass min-h-40 rounded-3xl" aria-hidden="true" />
          )}
          <LeaderboardPanel missions={missions.data} />
          {stats.data && <AchievementsPanel stats={stats.data} />}
          <HistoryPanel entries={history.data ?? []} />
        </div>
      )}
    </Container>
  )
}
