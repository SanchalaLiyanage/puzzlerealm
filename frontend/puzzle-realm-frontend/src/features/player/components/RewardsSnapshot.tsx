import { ArrowRight, Coins, Gift } from 'lucide-react'
import { Link } from 'react-router-dom'
import { useRewards } from '../../rewards/hooks/useRewards'

/** Compact view of the rewards ledger; the full store lives on /rewards. */
export function RewardsSnapshot() {
  const { data, isLoading, isError } = useRewards()
  const summary = data?.summary

  return (
    <section
      aria-labelledby="rewards-heading"
      className="glass flex flex-col rounded-3xl p-6 sm:p-7"
    >
      <h2
        id="rewards-heading"
        className="flex items-center gap-2.5 font-display text-xl font-bold text-white"
      >
        <Coins className="size-5 text-gold-400" aria-hidden="true" /> Rewards
      </h2>
      {isLoading ? (
        <div
          className="mt-5 h-28 animate-pulse rounded-xl bg-white/5"
          role="status"
          aria-label="Loading rewards"
        />
      ) : isError || !summary ? (
        <p className="mt-4 text-sm text-slate-300">Rewards are unavailable right now.</p>
      ) : (
        <>
          <p className="mt-5 font-display text-4xl font-extrabold text-gradient-gold">
            {summary.availablePoints.toLocaleString()}
          </p>
          <p className="text-sm text-slate-400">points available</p>
          <dl className="mt-5 grid grid-cols-2 gap-3 text-sm">
            <div className="rounded-xl bg-black/20 p-3">
              <dt className="text-slate-400">Lifetime</dt>
              <dd className="mt-0.5 font-semibold text-white">
                {summary.lifetimePoints.toLocaleString()}
              </dd>
            </div>
            <div className="rounded-xl bg-black/20 p-3">
              <dt className="text-slate-400">Claimed</dt>
              <dd className="mt-0.5 font-semibold text-white">{summary.rewardsClaimed}</dd>
            </div>
          </dl>
          {summary.nextReward && (
            <p className="mt-4 flex items-start gap-2 text-sm text-slate-300">
              <Gift className="mt-0.5 size-4 shrink-0 text-gold-400" aria-hidden="true" />
              <span>
                <span className="font-semibold text-white">
                  {summary.nextReward.pointsNeeded.toLocaleString()}
                </span>{' '}
                more points to unlock {summary.nextReward.name}.
              </span>
            </p>
          )}
        </>
      )}
      <Link
        to="/rewards"
        className="mt-auto flex items-center gap-2 pt-6 text-sm font-semibold text-gold-400 transition hover:text-gold-300"
      >
        Open reward store <ArrowRight className="size-4" aria-hidden="true" />
      </Link>
    </section>
  )
}
