import type { LucideIcon } from 'lucide-react'
import type { ReactNode } from 'react'

interface EmptyStateProps {
  icon: LucideIcon
  title: string
  description: string
  action?: ReactNode
}

export function EmptyState({ icon: Icon, title, description, action }: EmptyStateProps) {
  return (
    <div className="flex flex-col items-center rounded-3xl border border-dashed border-white/15 glass px-6 py-16 text-center">
      <span className="grid size-14 place-items-center rounded-2xl bg-gold-400/10 text-gold-400 ring-1 ring-gold-400/30">
        <Icon className="size-7" aria-hidden="true" />
      </span>
      <h2 className="mt-5 font-display text-xl font-bold text-white">{title}</h2>
      <p className="mt-2 max-w-md text-slate-400">{description}</p>
      {action && <div className="mt-6">{action}</div>}
    </div>
  )
}
