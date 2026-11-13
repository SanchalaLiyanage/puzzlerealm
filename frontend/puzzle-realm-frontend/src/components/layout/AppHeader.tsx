import { Bell, Menu } from 'lucide-react'
import { UserMenu } from './UserMenu'

interface AppHeaderProps {
  menuOpen: boolean
  onMenuToggle: () => void
}

/** Top bar shared by every signed-in page: drawer toggle (mobile), notifications and account menu. */
export function AppHeader({ menuOpen, onMenuToggle }: AppHeaderProps) {
  return (
    <header className="sticky top-0 z-30 flex h-16 items-center justify-between gap-4 bg-realm-950/80 px-5 backdrop-blur-xl sm:px-8 lg:static lg:bg-transparent lg:backdrop-blur-none xl:px-10">
      <button
        type="button"
        onClick={onMenuToggle}
        aria-expanded={menuOpen}
        aria-controls="app-sidebar"
        aria-label="Toggle navigation menu"
        className="grid size-10 place-items-center rounded-xl border border-white/15 text-white transition hover:bg-white/10 lg:hidden"
      >
        <Menu className="size-5" />
      </button>

      <div className="ml-auto flex items-center gap-4">
        <button
          type="button"
          aria-label="Notifications"
          className="relative grid size-10 place-items-center rounded-full text-white transition hover:bg-white/10"
        >
          <Bell className="size-6" aria-hidden="true" />
        </button>
        <UserMenu />
      </div>
    </header>
  )
}
