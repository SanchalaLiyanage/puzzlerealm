import { ArrowRight, Award, Layers, Target, Trophy } from 'lucide-react'
import { Link } from 'react-router-dom'
import headerArt from '../../../assets/landing/dash-header.jpg'
import { useAuth } from '../../auth/hooks/useAuth'
import { GameCard } from '../../landing/components/GameShowcase'
import { showcaseGames } from '../../landing/data'
import { usePlayerProfile } from '../../player/hooks/usePlayerProfile'
import { usePlayerStatistics } from '../../player/hooks/usePlayerStatistics'
import { DailyQuestBanner } from '../components/DailyQuestBanner'
import { StatCard } from '../components/StatCard'

export function DashboardPage() {
  const { data: user } = useAuth()
  const { data: profile, isLoading } = usePlayerProfile()
  const { data: results, isLoading: resultsLoading } = usePlayerStatistics()
  const name = profile?.displayName ?? user?.displayName ?? 'Player'

  // Results come from the statistics read model, which is fed by domain events and can trail a finished game by a few seconds.
  const stats = [
    {
      icon: Trophy,
      label: 'Games Won',
      value: results?.gamesWon ?? null,
      highlighted: true,
      loading: resultsLoading,
    },
    {
      icon: Layers,
      label: 'Games Played',
      value: results?.gamesPlayed ?? null,
      loading: resultsLoading,
    },
    {
      icon: Target,
      label: 'Win Rate',
      value: results?.winRate === undefined ? null : `${results.winRate}%`,
      loading: resultsLoading,
    },
    {
      icon: Award,
      label: 'Total Points',
      value: profile?.experiencePoints ?? null,
      loading: isLoading,
    },
  ]

  return (
    <div className="px-5 pb-4 sm:px-8 xl:px-10">
      <section
        aria-labelledby="welcome-heading"
        className="relative -mx-5 -mt-16 px-5 pb-8 pt-20 sm:-mx-8 sm:px-8 xl:-mx-10 xl:px-10"
      >
        <img
          src={headerArt}
          alt=""
          aria-hidden="true"
          className="pointer-events-none absolute right-0 top-0 -z-10 hidden h-full w-[42%] object-cover object-left [mask-image:linear-gradient(to_right,transparent,black_45%),linear-gradient(to_bottom,black_55%,transparent)] [mask-composite:intersect] lg:block"
        />
        <p className="text-xs font-semibold uppercase tracking-[0.35em] text-slate-200">
          Game Dashboard
        </p>
        <h1
          id="welcome-heading"
          className="mt-3 animate-fade-up font-display text-4xl font-extrabold tracking-tight text-white xl:text-5xl"
        >
          Welcome back, <span className="text-gradient-gold">{name}!</span>
        </h1>
        <p className="mt-3 max-w-xl text-slate-200">
          Continue your puzzle journey, track your progress, and take on new challenges.
        </p>
      </section>

      <section aria-label="Your statistics" className="grid grid-cols-2 gap-4 xl:grid-cols-4">
        {stats.map((stat) => (
          <StatCard key={stat.label} {...stat} />
        ))}
      </section>

      <div className="mt-6">
        <DailyQuestBanner />
      </div>

      <section aria-labelledby="hub-heading" className="mt-9">
        <div className="mb-5 flex items-center justify-between">
          <h2
            id="hub-heading"
            className="flex items-center gap-4 font-display text-2xl font-bold text-white"
          >
            Game Hub <span className="h-0.5 w-12 rounded bg-gold-400" aria-hidden="true" />
          </h2>
          <Link
            to="/play"
            className="flex items-center gap-2 text-sm font-semibold text-gold-400 transition hover:text-gold-300"
          >
            View All Games <ArrowRight className="size-4" aria-hidden="true" />
          </Link>
        </div>
        <div className="grid gap-5 md:grid-cols-2 2xl:grid-cols-3">
          {showcaseGames.map((game) => (
            <GameCard key={game.id} game={game} />
          ))}
        </div>
      </section>
    </div>
  )
}
