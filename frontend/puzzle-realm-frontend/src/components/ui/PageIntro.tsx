import type { ReactNode } from 'react'

interface PageIntroProps {
  eyebrow: string
  title: string
  description: string
  children?: ReactNode
}

/** Consistent page heading block used by every inner page. */
export function PageIntro({ eyebrow, title, description, children }: PageIntroProps) {
  return (
    <header className="max-w-3xl">
      <p className="mb-4 flex items-center gap-3 text-xs font-semibold uppercase tracking-[0.3em] text-gold-400">
        <span className="h-px w-10 bg-gold-400/60" aria-hidden="true" />
        {eyebrow}
      </p>
      <h1 className="font-display text-3xl font-extrabold tracking-tight text-white sm:text-4xl [text-shadow:0_2px_30px_rgba(245,185,66,0.15)]">
        {title}
      </h1>
      <p className="mt-4 text-base leading-relaxed text-slate-300">{description}</p>
      {children && <div className="mt-6">{children}</div>}
    </header>
  )
}
