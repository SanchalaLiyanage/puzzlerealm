import { Gift, PartyPopper } from 'lucide-react'
import { formatPoints } from '../format'
import type { RewardsSummary } from '../types'
import { RewardIcon } from './RewardIcon'

const RADIUS = 80
const CIRCUMFERENCE = 2 * Math.PI * RADIUS

/** Progress toward the next reward the player cannot afford yet; a full ring means everything purchasable is within reach. */
export function ProgressPanel({
  summary,
  catalogIcons,
}: {
  summary: RewardsSummary
  catalogIcons: Record<string, string>
}) {
  const next = summary.nextReward
  const target = next?.cost ?? Math.max(summary.availablePoints, 1)
  const fraction = Math.min(1, summary.availablePoints / target)

  return (
    <aside aria-label="Your progress" className="glass rounded-3xl border-gold-400/40 p-6">
      <h2 className="font-display text-2xl font-extrabold text-white">Your Progress</h2>
      <div
        role="progressbar"
        aria-label="Points toward next reward"
        aria-valuemin={0}
        aria-valuemax={target}
        aria-valuenow={Math.min(summary.availablePoints, target)}
        className="relative mx-auto mt-6 size-52"
      >
        <svg viewBox="0 0 200 200" className="size-full -rotate-90" aria-hidden="true">
          <circle
            cx="100"
            cy="100"
            r={RADIUS}
            fill="none"
            stroke="rgb(255 255 255 / 0.08)"
            strokeWidth="12"
          />
          <circle
            cx="100"
            cy="100"
            r={RADIUS}
            fill="none"
            stroke="url(#ring-gold)"
            strokeWidth="12"
            strokeLinecap="round"
            strokeDasharray={CIRCUMFERENCE}
            strokeDashoffset={CIRCUMFERENCE * (1 - fraction)}
            className="transition-[stroke-dashoffset] duration-700"
          />
          <defs>
            <linearGradient id="ring-gold" x1="0" y1="0" x2="1" y2="1">
              <stop offset="0" stopColor="#fbd77a" />
              <stop offset="1" stopColor="#e19b21" />
            </linearGradient>
          </defs>
        </svg>
        <div className="absolute inset-0 flex flex-col items-center justify-center text-center">
          <Gift className="size-9 text-gold-400" strokeWidth={1.5} aria-hidden="true" />
          <p className="mt-2 font-display text-2xl font-extrabold text-white">
            {formatPoints(summary.availablePoints)}
            <span className="text-base font-medium text-slate-300"> / {formatPoints(target)}</span>
          </p>
          <p className="text-sm text-slate-300">Points</p>
        </div>
      </div>

      <h3 className="mt-6 border-b border-white/10 pb-2 font-display text-lg font-extrabold text-white">
        Next Reward
      </h3>
      <div className="mt-3 flex items-center gap-4 rounded-xl border border-white/10 bg-black/20 p-3">
        {next ? (
          <RewardIcon
            name={catalogIcons[next.code] ?? 'gift'}
            className="size-9 shrink-0 text-gold-400"
            strokeWidth={1.5}
            aria-hidden="true"
          />
        ) : (
          <PartyPopper
            className="size-9 shrink-0 text-gold-400"
            strokeWidth={1.5}
            aria-hidden="true"
          />
        )}
        <div>
          <p className="font-semibold text-white">
            {next ? next.name : 'Everything is within reach'}
          </p>
          <p className="text-sm text-slate-300">
            {next
              ? `at ${formatPoints(next.cost)} Points · ${formatPoints(next.pointsNeeded)} to go`
              : 'You can afford every reward in the store.'}
          </p>
        </div>
      </div>
      <p className="mt-4 text-xs text-slate-400">
        Lifetime points earned: {formatPoints(summary.lifetimePoints)}
      </p>
    </aside>
  )
}
