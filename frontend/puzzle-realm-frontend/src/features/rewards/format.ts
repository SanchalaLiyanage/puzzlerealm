const numberFormat = new Intl.NumberFormat('en-US')

export const formatPoints = (value: number) => numberFormat.format(value)

export const formatDate = (iso: string) =>
  new Date(iso).toLocaleDateString('en-GB', { day: 'numeric', month: 'short', year: 'numeric' })

/** Per-reward accent so each card keeps the glow colour of the design. */
export const ACCENTS: Record<string, { card: string; icon: string }> = {
  EXTRA_TIME: { card: 'border-aqua-400/40 from-aqua-400/15', icon: 'text-aqua-400' },
  EXTRA_LIFE: { card: 'border-rose-400/40 from-rose-500/15', icon: 'text-rose-400' },
  HINT_PACK: { card: 'border-violet-400/40 from-violet-500/15', icon: 'text-violet-300' },
  PREMIUM_BADGE: { card: 'border-gold-400/50 from-gold-400/15', icon: 'text-gold-400' },
}
export const DEFAULT_ACCENT = { card: 'border-white/15 from-white/10', icon: 'text-gold-300' }
