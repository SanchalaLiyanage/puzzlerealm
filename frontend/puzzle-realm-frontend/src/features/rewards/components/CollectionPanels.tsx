import { Gift, Package } from 'lucide-react'
import { Link } from 'react-router-dom'
import { buttonStyles } from '../../../components/ui/buttonStyles'
import { EmptyState } from '../../../components/ui/EmptyState'
import { formatDate, formatPoints } from '../format'
import type { Achievement, Redemption } from '../types'
import { RewardIcon } from './RewardIcon'

export function MyRewardsPanel({
  redemptions,
  onBrowse,
}: {
  redemptions: Redemption[]
  onBrowse: () => void
}) {
  if (redemptions.length === 0) {
    return (
      <EmptyState
        icon={Package}
        title="No rewards claimed yet"
        description="Spend your points in the Reward Store and your purchases will be kept here."
        action={
          <button type="button" onClick={onBrowse} className={buttonStyles('primary')}>
            Browse the store
          </button>
        }
      />
    )
  }
  return (
    <ul aria-label="Claimed rewards" className="grid gap-3 sm:grid-cols-2">
      {redemptions.map((redemption) => (
        <li key={redemption.id} className="glass flex items-center gap-4 rounded-2xl p-4">
          <RewardIcon
            name={redemption.icon}
            className="size-9 shrink-0 text-gold-400"
            strokeWidth={1.5}
            aria-hidden="true"
          />
          <div className="min-w-0 flex-1">
            <p className="truncate font-semibold text-white">{redemption.name}</p>
            <p className="text-sm text-slate-300">Claimed {formatDate(redemption.redeemedAt)}</p>
          </div>
          <p className="text-sm font-semibold text-slate-200">−{formatPoints(redemption.cost)}</p>
        </li>
      ))}
    </ul>
  )
}

export function AchievementsPanel({ achievements }: { achievements: Achievement[] }) {
  return (
    <ul aria-label="Achievements" className="grid gap-3 sm:grid-cols-2">
      {achievements.map((achievement) => {
        const percent = Math.round((achievement.progress / achievement.target) * 100)
        return (
          <li
            key={achievement.code}
            aria-label={`${achievement.title}, ${achievement.unlocked ? 'unlocked' : 'locked'}`}
            className={`glass rounded-2xl p-4 ${achievement.unlocked ? 'border-gold-400/50' : 'opacity-80'}`}
          >
            <div className="flex items-center gap-4">
              <RewardIcon
                name={achievement.unlocked ? achievement.icon : 'lock'}
                className={`size-9 shrink-0 ${achievement.unlocked ? 'text-gold-400' : 'text-slate-400'}`}
                strokeWidth={1.5}
                aria-hidden="true"
              />
              <div className="min-w-0 flex-1">
                <p className="font-semibold text-white">{achievement.title}</p>
                <p className="text-sm text-slate-300">{achievement.description}</p>
              </div>
            </div>
            {achievement.unlocked ? (
              <p className="mt-3 text-xs font-semibold uppercase tracking-wider text-gold-300">
                Unlocked {achievement.unlockedAt ? formatDate(achievement.unlockedAt) : ''}
              </p>
            ) : (
              <div className="mt-3">
                <div className="h-2 overflow-hidden rounded-full bg-white/10" aria-hidden="true">
                  <div
                    className="h-full rounded-full bg-linear-to-r from-gold-300 to-gold-500"
                    style={{ width: `${percent}%` }}
                  />
                </div>
                <p className="mt-1 text-xs text-slate-300">
                  {formatPoints(achievement.progress)} / {formatPoints(achievement.target)}
                </p>
              </div>
            )}
          </li>
        )
      })}
    </ul>
  )
}

export function StoreEmpty() {
  return (
    <EmptyState
      icon={Gift}
      title="Nothing matches this filter"
      description="Play a round to earn more points, or switch the filter to see every reward."
      action={
        <Link to="/play" className={buttonStyles('primary')}>
          Play a round
        </Link>
      }
    />
  )
}
