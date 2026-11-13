import { Check, Coins } from 'lucide-react'
import { buttonStyles } from '../../../components/ui/buttonStyles'
import { ACCENTS, DEFAULT_ACCENT, formatPoints } from '../format'
import type { CatalogItem } from '../types'
import { RewardIcon } from './RewardIcon'

interface RewardCardProps {
  item: CatalogItem
  pointsNeeded: number
  onRedeem: (item: CatalogItem) => void
}

/** One store item. The button states mirror the server rules (already owned / not enough points) but the server stays the authority. */
export function RewardCard({ item, pointsNeeded, onRedeem }: RewardCardProps) {
  const accent = ACCENTS[item.code] ?? DEFAULT_ACCENT
  return (
    <li
      className={`glass flex flex-col items-center rounded-2xl bg-linear-to-b to-realm-900/60 p-5 text-center ${accent.card}`}
    >
      <div className="grid size-20 place-items-center rounded-full bg-black/25">
        <RewardIcon
          name={item.icon}
          className={`size-11 drop-shadow-[0_0_14px_currentColor] ${accent.icon}`}
          strokeWidth={1.5}
          aria-hidden="true"
        />
      </div>
      <h3 className="mt-4 font-display text-xl font-extrabold text-white">{item.name}</h3>
      <p className="mt-2 min-h-10 text-sm leading-snug text-slate-300">{item.description}</p>
      <p className="mt-4 flex items-center gap-2 font-semibold text-white">
        <Coins className="size-4 text-gold-400" aria-hidden="true" />
        {formatPoints(item.cost)} Points
      </p>
      {item.limitReached ? (
        <p className="mt-4 flex w-full items-center justify-center gap-2 rounded-lg border border-white/15 px-5 py-2 text-sm font-semibold text-emerald-300">
          <Check className="size-4" aria-hidden="true" /> In your collection
        </p>
      ) : (
        <button
          type="button"
          disabled={!item.affordable}
          onClick={() => onRedeem(item)}
          aria-label={`Redeem ${item.name}`}
          className={buttonStyles('primary', 'md', 'mt-4 w-full')}
        >
          {item.affordable ? 'Redeem' : `${formatPoints(pointsNeeded)} more points`}
        </button>
      )}
    </li>
  )
}
