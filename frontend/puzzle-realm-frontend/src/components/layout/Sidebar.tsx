import { NavLink } from 'react-router-dom'
import waveArt from '../../assets/landing/dash-sidebar-wave.jpg'
import { BrandLogo } from '../ui/BrandLogo'
import { primaryNav, secondaryNav, type AppNavItem } from './navigation'

const linkClass = ({ isActive }: { isActive: boolean }) =>
  `group flex items-center gap-3.5 rounded-xl border px-4 py-3 text-[0.95rem] font-medium transition ${
    isActive
      ? 'border-gold-400/70 bg-linear-to-r from-gold-400/20 to-gold-400/5 text-white shadow-[0_0_24px_-6px_rgba(245,185,66,0.45)]'
      : 'border-transparent text-slate-300 hover:bg-white/5 hover:text-white'
  }`

function NavGroup({
  items,
  onNavigate,
  label,
}: {
  items: AppNavItem[]
  onNavigate: () => void
  label: string
}) {
  return (
    <nav aria-label={label}>
      <ul className="space-y-1.5">
        {items.map(({ label: text, to, icon: Icon }) => (
          <li key={to}>
            <NavLink to={to} onClick={onNavigate} className={linkClass}>
              {({ isActive }) => (
                <>
                  <Icon
                    className={`size-5 shrink-0 ${isActive ? 'text-gold-400' : 'text-slate-300 group-hover:text-white'}`}
                    aria-hidden="true"
                  />
                  {text}
                </>
              )}
            </NavLink>
          </li>
        ))}
      </ul>
    </nav>
  )
}

interface SidebarProps {
  open: boolean
  onClose: () => void
}

/** Persistent navigation on desktop; an accessible slide-over drawer below the lg breakpoint. */
export function Sidebar({ open, onClose }: SidebarProps) {
  return (
    <>
      {open && (
        <div
          className="fixed inset-0 z-40 bg-black/60 backdrop-blur-sm lg:hidden"
          onClick={onClose}
          aria-hidden="true"
        />
      )}
      <aside
        id="app-sidebar"
        aria-label="Sidebar"
        className={`fixed inset-y-0 left-0 z-50 flex w-[16rem] flex-col overflow-hidden border-r border-white/10 bg-realm-900 transition-transform duration-300 lg:sticky lg:top-0 lg:h-screen lg:translate-x-0 ${
          open ? 'translate-x-0' : '-translate-x-full'
        }`}
      >
        <div className="px-5 pb-6 pt-7">
          <BrandLogo compact onClick={onClose} to="/dashboard" />
        </div>

        <div className="flex flex-1 flex-col gap-5 px-4">
          <NavGroup items={primaryNav} onNavigate={onClose} label="Main" />
          <hr className="border-white/10" />
          <NavGroup items={secondaryNav} onNavigate={onClose} label="Account" />
        </div>

        <img
          src={waveArt}
          alt=""
          aria-hidden="true"
          className="pointer-events-none mt-auto w-full opacity-80 [mask-image:linear-gradient(to_bottom,transparent,black_40%)]"
        />
      </aside>
    </>
  )
}
