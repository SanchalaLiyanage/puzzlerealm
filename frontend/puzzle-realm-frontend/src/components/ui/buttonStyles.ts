type Variant = 'primary' | 'outline' | 'ghost'
type Size = 'md' | 'lg'

const base =
  'inline-flex items-center justify-center gap-2.5 font-semibold transition disabled:cursor-not-allowed disabled:opacity-50'

const variants: Record<Variant, string> = {
  primary:
    'bg-linear-to-b from-gold-300 to-gold-500 text-realm-950 shadow-[0_8px_24px_rgba(245,185,66,0.25)] enabled:hover:-translate-y-0.5 enabled:hover:brightness-110',
  outline: 'border border-white/70 text-white hover:bg-white/10',
  ghost: 'text-slate-200 hover:bg-white/5 hover:text-white',
}

const sizes: Record<Size, string> = {
  md: 'rounded-lg px-5 py-2 text-sm',
  lg: 'rounded-xl px-6 py-3 text-base',
}

/** Class names shared by <button> and <Link> so both render identically. */
export function buttonStyles(variant: Variant = 'primary', size: Size = 'md', extra = '') {
  return `${base} ${variants[variant]} ${sizes[size]} ${extra}`.trim()
}
