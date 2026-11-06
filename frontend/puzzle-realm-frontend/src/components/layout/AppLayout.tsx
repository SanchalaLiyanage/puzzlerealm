import { useEffect, useState } from 'react'
import { Outlet, ScrollRestoration } from 'react-router-dom'
import { AppearanceEffects } from '../../features/settings/components/AppearanceEffects'
import { AppHeader } from './AppHeader'
import { Sidebar } from './Sidebar'

/** Signed-in shell: shared sidebar and header around every authenticated page. */
export function AppLayout() {
  const [menuOpen, setMenuOpen] = useState(false)

  useEffect(() => {
    if (!menuOpen) return
    const onKeyDown = (event: KeyboardEvent) => event.key === 'Escape' && setMenuOpen(false)
    document.addEventListener('keydown', onKeyDown)
    return () => document.removeEventListener('keydown', onKeyDown)
  }, [menuOpen])

  return (
    <div className="relative isolate flex min-h-screen bg-realm-950 text-slate-100">
      <div aria-hidden="true" className="pointer-events-none fixed inset-0 -z-10 overflow-hidden">
        <div className="absolute -right-32 -top-32 size-[36rem] rounded-full bg-sky-500/10 blur-[120px]" />
        <div className="absolute bottom-0 right-1/4 size-[30rem] rounded-full bg-gold-400/5 blur-[130px]" />
      </div>

      <AppearanceEffects />
      <Sidebar open={menuOpen} onClose={() => setMenuOpen(false)} />

      <div className="flex min-w-0 flex-1 flex-col">
        <AppHeader menuOpen={menuOpen} onMenuToggle={() => setMenuOpen((open) => !open)} />
        <main id="main" className="flex-1 pb-12">
          <Outlet />
        </main>
      </div>
      <ScrollRestoration />
    </div>
  )
}
