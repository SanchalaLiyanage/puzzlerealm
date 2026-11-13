import { Award, Layers, Star, Target, Trophy } from 'lucide-react'
import { Container } from '../../../components/layout/Container'
import { ErrorMessage } from '../../../components/ui/ErrorMessage'
import { StatCard } from '../../dashboard/components/StatCard'
import { useAuth } from '../../auth/hooks/useAuth'
import { AchievementShowcase } from '../components/AchievementShowcase'
import { GamePerformance } from '../components/GamePerformance'
import { ProfileHero } from '../components/ProfileHero'
import { RewardsSnapshot } from '../components/RewardsSnapshot'
import { usePlayerProfile } from '../hooks/usePlayerProfile'
import { usePlayerStatistics } from '../hooks/usePlayerStatistics'

export function ProfilePage() {
  const { data: user } = useAuth()
  const profile = usePlayerProfile()
  const statistics = usePlayerStatistics()
  if (!user) return null

  const results = statistics.data
  // Results come from the statistics read model (fed by domain events), so they can trail a finished game by a few seconds.
  const stats = [
    { icon: Layers, label: 'Games Played', value: results?.gamesPlayed ?? null },
    { icon: Trophy, label: 'Games Won', value: results?.gamesWon ?? null, highlighted: true },
    {
      icon: Target,
      label: 'Win Rate',
      value: results?.winRate === undefined ? null : `${Math.round(results.winRate)}%`,
    },
    { icon: Star, label: 'Best Score', value: results?.bestScore ?? null },
    { icon: Award, label: 'Total Score', value: results?.totalScore ?? null },
  ]

  const details = [
    { label: 'Username', value: user.username },
    { label: 'Email', value: user.email },
    { label: 'Role', value: user.role === 'ADMIN' ? 'Administrator' : 'Player' },
  ]

  return (
    <Container className="space-y-6 py-8 sm:py-10">
      {profile.data ? (
        <ProfileHero profile={profile.data} />
      ) : profile.isError ? (
        <ErrorMessage message="Your profile could not be loaded. Please refresh the page." />
      ) : (
        <div
          className="glass h-80 animate-pulse rounded-3xl"
          role="status"
          aria-label="Loading profile"
        />
      )}

      <section
        aria-label="Your statistics"
        className="grid grid-cols-2 gap-4 lg:grid-cols-3 2xl:grid-cols-5"
      >
        {stats.map((stat) => (
          <StatCard key={stat.label} {...stat} loading={statistics.isLoading} />
        ))}
      </section>

      <div className="grid gap-6 xl:grid-cols-[minmax(0,2fr)_minmax(0,1fr)]">
        <GamePerformance games={results?.byGame} loading={statistics.isLoading} />
        <RewardsSnapshot />
      </div>

      <AchievementShowcase />

      <section aria-labelledby="account-heading" className="glass rounded-3xl p-6 sm:p-7">
        <h2 id="account-heading" className="font-display text-xl font-bold text-white">
          Account
        </h2>
        <dl className="mt-4 divide-y divide-white/10 text-sm">
          {details.map(({ label, value }) => (
            <div key={label} className="flex justify-between gap-4 py-3">
              <dt className="text-slate-400">{label}</dt>
              <dd className="truncate font-medium text-white">{value}</dd>
            </div>
          ))}
        </dl>
        <p className="mt-3 text-xs text-slate-500">
          Your email and username are private to your account and are never shown on leaderboards.
        </p>
      </section>
    </Container>
  )
}
