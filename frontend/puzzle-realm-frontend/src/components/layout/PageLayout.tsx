import { Outlet, ScrollRestoration } from 'react-router-dom'
import { Footer } from './Footer'
import { Header } from './Header'

/** Soft aurora glows and a faint grid give every page depth without competing with content. */
function AmbientBackground() {
  return (
    <div aria-hidden="true" className="pointer-events-none fixed inset-0 -z-10 overflow-hidden">
      <div className="absolute -left-40 -top-40 size-[42rem] rounded-full bg-sky-500/15 blur-[120px]" />
      <div className="absolute -right-32 top-1/4 size-[38rem] rounded-full bg-gold-400/10 blur-[130px]" />
      <div className="absolute -bottom-40 left-1/3 size-[36rem] rounded-full bg-violet-500/10 blur-[130px]" />
      <div className="absolute inset-0 bg-[linear-gradient(rgb(255_255_255/0.025)_1px,transparent_1px),linear-gradient(90deg,rgb(255_255_255/0.025)_1px,transparent_1px)] bg-[size:3.5rem_3.5rem] [mask-image:radial-gradient(ellipse_at_center,black_30%,transparent_75%)]" />
    </div>
  )
}

/** Shared shell: every route renders inside the same header and footer. */
export function PageLayout() {
  return (
    <div className="relative isolate flex min-h-screen flex-col bg-realm-950 text-slate-100">
      <AmbientBackground />
      <a
        href="#main"
        className="sr-only z-[60] rounded-lg bg-gold-400 px-4 py-2 font-semibold text-realm-950 focus:not-sr-only focus:fixed focus:left-4 focus:top-4"
      >
        Skip to content
      </a>
      <Header />
      <main id="main" className="flex-1">
        <Outlet />
      </main>
      <Footer />
      <ScrollRestoration />
    </div>
  )
}
