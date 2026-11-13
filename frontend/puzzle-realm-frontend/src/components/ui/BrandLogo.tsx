import { Link } from 'react-router-dom'

export function CrownIcon({ className = '' }: { className?: string }) {
  return (
    <svg viewBox="0 0 48 44" className={className} aria-hidden="true">
      <defs>
        <linearGradient id="crown-gold" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stopColor="#ffe29a" />
          <stop offset="1" stopColor="#e19b21" />
        </linearGradient>
      </defs>
      <path d="M4 36 1 12l11 9L24 3l12 18 11-9-3 24z" fill="url(#crown-gold)" />
      <rect x="5" y="38" width="38" height="5" rx="2" fill="#c47f12" />
      <circle cx="24" cy="26" r="3" fill="#7a3f06" opacity=".55" />
    </svg>
  )
}

interface BrandLogoProps {
  onClick?: () => void
  /** Destination of the logo link; signed-in shells point it at the dashboard. */
  to?: string
  /** Smaller wordmark for narrow containers such as the sidebar. */
  compact?: boolean
}

export function BrandLogo({ onClick, to = '/', compact = false }: BrandLogoProps) {
  return (
    <Link
      to={to}
      onClick={onClick}
      aria-label="Puzzle Realm home"
      className="flex items-center gap-3"
    >
      <CrownIcon
        className={`drop-shadow-[0_2px_8px_rgba(245,185,66,0.45)] ${compact ? 'h-7 w-8' : 'h-9 w-10'}`}
      />
      <span
        className={`whitespace-nowrap font-display font-bold tracking-tight text-white ${compact ? 'text-xl' : 'text-[1.65rem]'}`}
      >
        Puzzle <span className="text-gold-400">Realm</span>
      </span>
    </Link>
  )
}
