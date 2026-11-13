import {
  Bell,
  CalendarDays,
  Gamepad2,
  House,
  Info,
  LogOut,
  Menu,
  Trophy,
  X,
  type LucideIcon,
} from 'lucide-react'
import { useState } from 'react'
import { Link, NavLink, useNavigate } from 'react-router-dom'
import { useAuth, useLogout } from '../../features/auth/hooks/useAuth'
import { BrandLogo } from '../ui/BrandLogo'
import { buttonStyles } from '../ui/buttonStyles'
import { Container } from './Container'

interface NavItem {
  label: string
  to: string
  icon: LucideIcon
}

const navItems: NavItem[] = [
  { label: 'Home', to: '/', icon: House },
  { label: 'Games', to: '/games', icon: Gamepad2 },
  { label: 'Leaderboard', to: '/leaderboard', icon: Trophy },
  { label: 'Events', to: '/events', icon: CalendarDays },
  { label: 'About', to: '/about', icon: Info },
]

const navLinkClass = ({ isActive }: { isActive: boolean }) =>
  `flex items-center gap-2.5 rounded-xl px-4 py-2.5 text-[0.95rem] font-semibold transition ${
    isActive
      ? 'bg-linear-to-b from-white/10 to-white/[0.03] text-white shadow-[inset_0_-2px_0_0_var(--color-gold-400)] ring-1 ring-white/10'
      : 'text-slate-200 hover:bg-white/5 hover:text-white'
  }`

function AccountActions({ onNavigate }: { onNavigate?: () => void }) {
  const { data: user } = useAuth()
  const logout = useLogout()
  const navigate = useNavigate()

  if (user) {
    return (
      <>
        <Link
          to="/dashboard"
          onClick={onNavigate}
          className="flex items-center gap-3 rounded-xl py-1 pl-1 pr-3 text-sm font-semibold text-white transition hover:bg-white/10"
        >
          <span
            className="grid size-9 place-items-center rounded-full bg-linear-to-b from-gold-300 to-gold-500 font-bold text-realm-950"
            aria-hidden="true"
          >
            {user.displayName.charAt(0).toUpperCase()}
          </span>
          <span className="max-w-32 truncate">{user.displayName}</span>
        </Link>
        <button
          type="button"
          className={buttonStyles('outline')}
          disabled={logout.isPending}
          onClick={() => {
            onNavigate?.()
            logout.mutate(undefined, { onSettled: () => navigate('/') })
          }}
        >
          <LogOut className="size-4" aria-hidden="true" /> Log Out
        </button>
      </>
    )
  }

  return (
    <>
      <Link to="/login" onClick={onNavigate} className={buttonStyles('outline')}>
        Log In
      </Link>
      <Link to="/signup" onClick={onNavigate} className={buttonStyles('primary')}>
        Sign Up
      </Link>
    </>
  )
}

export function Header() {
  const [menuOpen, setMenuOpen] = useState(false)
  const closeMenu = () => setMenuOpen(false)

  return (
    <header className="sticky top-0 z-50 border-b border-white/10 bg-realm-950/70 shadow-[0_8px_30px_-12px_rgba(0,0,0,0.6)] backdrop-blur-2xl">
      <Container as="nav" className="flex h-16 items-center gap-6">
        <BrandLogo onClick={closeMenu} />
        <span className="hidden h-9 w-px bg-white/15 lg:block" aria-hidden="true" />

        <div className="hidden items-center gap-1 lg:flex">
          {navItems.map(({ label, to, icon: Icon }) => (
            <NavLink key={label} to={to} end={to === '/'} className={navLinkClass}>
              <Icon className="size-5" aria-hidden="true" />
              {label}
            </NavLink>
          ))}
        </div>

        <div className="ml-auto hidden items-center gap-4 lg:flex">
          <span className="h-9 w-px bg-white/15" aria-hidden="true" />
          <button
            type="button"
            aria-label="Notifications"
            className="relative grid size-10 place-items-center rounded-full text-white transition hover:bg-white/10"
          >
            <Bell className="size-6" aria-hidden="true" />
          </button>
          <AccountActions />
        </div>

        <button
          type="button"
          className="ml-auto grid size-11 place-items-center rounded-xl border border-white/20 text-white transition hover:bg-white/10 lg:hidden"
          onClick={() => setMenuOpen((open) => !open)}
          aria-expanded={menuOpen}
          aria-controls="mobile-menu"
          aria-label="Toggle navigation menu"
        >
          {menuOpen ? <X className="size-6" /> : <Menu className="size-6" />}
        </button>
      </Container>

      {menuOpen && (
        <div id="mobile-menu" className="border-t border-white/10 bg-realm-900 px-5 py-4 lg:hidden">
          <div className="mx-auto grid max-w-xl gap-1">
            {navItems.map(({ label, to, icon: Icon }) => (
              <NavLink
                key={label}
                to={to}
                end={to === '/'}
                onClick={closeMenu}
                className={navLinkClass}
              >
                <Icon className="size-5" aria-hidden="true" />
                {label}
              </NavLink>
            ))}
            <div className="mt-3 flex flex-wrap items-center gap-3 border-t border-white/10 pt-4">
              <AccountActions onNavigate={closeMenu} />
            </div>
          </div>
        </div>
      )}
    </header>
  )
}
