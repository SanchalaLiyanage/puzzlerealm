import { Coins, Gift, Star, type LucideIcon } from 'lucide-react'
import { formatPoints } from '../format'
import type { RewardsSummary } from '../types'

function Stat({ icon: Icon, value, label }: { icon: LucideIcon; value: string; label: string }) {
  return (
    <div className="glass flex items-center gap-4 rounded-2xl border-gold-400/30 px-5 py-4">
      <Icon className="size-10 shrink-0 text-gold-400" strokeWidth={1.5} aria-hidden="true" />
      <div>
        <p className="font-display text-3xl font-extrabold leading-none text-white">{value}</p>
        <p className="mt-1 text-sm text-slate-300">{label}</p>
      </div>
    </div>
  )
}

export function SummaryCards({ summary }: { summary: RewardsSummary }) {
  return (
    <section aria-label="Rewards summary" className="grid gap-3 sm:grid-cols-3">
      <Stat icon={Coins} value={formatPoints(summary.availablePoints)} label="Available Points" />
      <Stat icon={Gift} value={formatPoints(summary.rewardsClaimed)} label="Rewards Claimed" />
      <Stat icon={Star} value={formatPoints(summary.achievementsUnlocked)} label="Achievements" />
    </section>
  )
}
