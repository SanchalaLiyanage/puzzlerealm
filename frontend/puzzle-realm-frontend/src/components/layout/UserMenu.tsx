import { ChevronDown, LogOut, Settings, UserRound } from 'lucide-react'
import { useEffect, useRef, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { useAuth, useLogout } from '../../features/auth/hooks/useAuth'
import { PlayerAvatar } from '../../features/leaderboard/components/PlayerAvatar'
import { usePlayerProfile } from '../../features/player/hooks/usePlayerProfile'

const itemClass =
  'flex w-full items-center gap-3 rounded-lg px-3 py-2.5 text-sm text-slate-200 transition hover:bg-white/10 hover:text-white'

export function UserMenu() {
  const { data: user } = useAuth()
  const { data: profile } = usePlayerProfile()
  const logout = useLogout()
  const navigate = useNavigate()
  const [open, setOpen] = useState(false)
  const rootRef = useRef<HTMLDivElement>(null)

  useEffect(() => {
    if (!open) return
    const onPointerDown = (event: PointerEvent) => {
      if (!rootRef.current?.contains(event.target as Node)) setOpen(false)
    }
    const onKeyDown = (event: KeyboardEvent) => event.key === 'Escape' && setOpen(false)
    document.addEventListener('pointerdown', onPointerDown)
    document.addEventListener('keydown', onKeyDown)
    return () => {
      document.removeEventListener('pointerdown', onPointerDown)
      document.removeEventListener('keydown', onKeyDown)
    }
  }, [open])

  if (!user) return null
  const name = profile?.displayName ?? user.displayName

  return (
    <div ref={rootRef} className="relative">
      <button
        type="button"
        aria-haspopup="menu"
        aria-expanded={open}
        onClick={() => setOpen((value) => !value)}
        className="glass flex items-center gap-3 rounded-2xl py-2 pl-2 pr-4 text-left transition hover:border-white/25"
      >
        <PlayerAvatar
          name={name}
          avatarKey={profile?.avatarKey ?? 'default'}
          imageUrl={profile?.avatarUrl}
        />
        <span className="hidden min-w-24 sm:block">
          <span className="block max-w-32 truncate text-sm font-semibold leading-tight text-white">
            {name}
          </span>
          <span className="block text-xs text-gold-400">
            {profile ? `Level ${profile.level}` : 'Player'}
          </span>
        </span>
        <ChevronDown
          className={`size-4 text-slate-300 transition ${open ? 'rotate-180' : ''}`}
          aria-hidden="true"
        />
      </button>

      {open && (
        <div
          role="menu"
          className="glass absolute right-0 top-full z-50 mt-2 w-56 rounded-2xl bg-realm-900 p-2 backdrop-blur-2xl"
        >
          <Link role="menuitem" to="/profile" onClick={() => setOpen(false)} className={itemClass}>
            <UserRound className="size-4" aria-hidden="true" /> Profile
          </Link>
          <Link role="menuitem" to="/settings" onClick={() => setOpen(false)} className={itemClass}>
            <Settings className="size-4" aria-hidden="true" /> Settings
          </Link>
          <button
            type="button"
            role="menuitem"
            disabled={logout.isPending}
            className={`${itemClass} text-rose-200 hover:text-rose-100`}
            onClick={() =>
              logout.mutate(undefined, { onSettled: () => navigate('/login', { replace: true }) })
            }
          >
            <LogOut className="size-4" aria-hidden="true" /> Log out
          </button>
        </div>
      )}
    </div>
  )
}
