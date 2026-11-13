import type { LucideIcon } from 'lucide-react'

interface StatCardProps {
  icon: LucideIcon
  label: string
  /** `null` renders an em dash for figures the backend does not provide yet. */
  value: number | string | null
  highlighted?: boolean
  loading?: boolean
}

export function StatCard({
  icon: Icon,
  label,
  value,
  highlighted = false,
  loading = false,
}: StatCardProps) {
  return (
    <div
      className={`glass lift flex items-center gap-4 rounded-2xl p-4 sm:p-5 ${
        highlighted ? 'border-gold-400/60 shadow-[0_0_30px_-8px_rgba(245,185,66,0.4)]' : ''
      }`}
    >
      <span
        className={`grid size-14 shrink-0 place-items-center rounded-xl bg-black/30 ring-1 ring-white/10 ${highlighted ? 'text-gold-400' : 'text-slate-100'}`}
      >
        <Icon className="size-7" strokeWidth={1.6} aria-hidden="true" />
      </span>
      <div className="min-w-0">
        {loading ? (
          <span
            className="block h-7 w-16 animate-pulse rounded-md bg-white/10"
            role="status"
            aria-label="Loading"
          />
        ) : (
          <p className="font-display text-2xl font-bold leading-none text-white">
            {value === null ? '—' : typeof value === 'number' ? value.toLocaleString() : value}
          </p>
        )}
        <p className="mt-1.5 truncate text-sm text-slate-300">{label}</p>
      </div>
    </div>
  )
}
