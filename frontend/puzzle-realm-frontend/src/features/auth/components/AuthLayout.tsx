import type { PropsWithChildren, ReactNode } from 'react'
import { ArrowLeft } from 'lucide-react'
import { Link } from 'react-router-dom'
import branchArt from '../../../assets/landing/auth-branch.jpg'
import sceneArt from '../../../assets/landing/auth-scene.jpg'
import { BrandLogo, CrownIcon } from '../../../components/ui/BrandLogo'

interface AuthLayoutProps extends PropsWithChildren {
  title: string
  subtitle: string
  footer: ReactNode
}

/** Full-screen split layout shared by the login and signup pages. */
export function AuthLayout({ title, subtitle, footer, children }: AuthLayoutProps) {
  return (
    <div className="grid min-h-screen bg-[#0b1d2e] lg:grid-cols-[56%_44%]">
      <aside
        className="relative hidden overflow-hidden bg-linear-to-b from-[#0f3650] via-[#1a4560] to-[#224156] lg:block"
        aria-hidden="true"
      >
        <img
          src={branchArt}
          alt=""
          className="absolute left-0 top-0 w-[44%] [mask-image:linear-gradient(to_right,black_60%,transparent),linear-gradient(to_bottom,black_60%,transparent)] [mask-composite:intersect]"
        />
        <img
          src={sceneArt}
          alt=""
          className="absolute bottom-0 left-0 w-full [mask-image:linear-gradient(to_bottom,transparent,black_18%)]"
        />
        <div className="relative flex flex-col items-center pt-[9vh] text-center">
          <CrownIcon className="h-14 w-16 drop-shadow-[0_4px_14px_rgba(245,185,66,0.5)]" />
          <p className="mt-2 font-display text-6xl font-bold tracking-tight text-white">
            Puzzle <span className="text-gold-400">Realm</span>
          </p>
          <p className="mt-5 flex items-center gap-5 text-xl text-slate-100">
            <span className="h-px w-20 bg-gold-400/70" />
            Solve · Play · Compete
            <span className="h-px w-20 bg-gold-400/70" />
          </p>
        </div>
      </aside>

      <main className="relative flex flex-col items-center justify-center bg-[radial-gradient(ellipse_at_top_right,#143a58_0%,transparent_60%),radial-gradient(ellipse_at_bottom_right,rgba(160,110,70,0.25)_0%,transparent_55%)] px-5 py-10 sm:px-10">
        <Link
          to="/"
          className="absolute left-5 top-5 z-10 inline-flex items-center gap-2 rounded-xl px-3 py-2 text-sm font-medium text-slate-200 transition hover:bg-white/10 hover:text-white focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-gold-400 sm:left-10 sm:top-8"
        >
          <ArrowLeft className="size-4" aria-hidden="true" />
          Back to home
        </Link>
        <div className="mb-8 lg:hidden">
          <BrandLogo />
        </div>

        <div className="w-full max-w-[42rem] rounded-[2rem] bg-linear-to-br from-sky-300/60 via-white/10 to-gold-400/70 p-px shadow-[0_20px_80px_rgba(0,0,0,0.32),0_0_60px_rgba(245,185,66,0.12)]">
          <div className="rounded-[calc(2rem-1px)] bg-[#0c2236]/95 px-7 py-9 backdrop-blur-xl sm:px-11 sm:py-10">
            <div className="mx-auto mb-5 h-1 w-12 rounded-full bg-linear-to-r from-sky-300 to-gold-400" />
            <h1 className="text-center font-display text-4xl font-bold tracking-tight text-white">
              {title}
            </h1>
            <p className="mt-3 text-center text-slate-200">{subtitle}</p>
            <div className="mt-9">{children}</div>
            <p className="mt-8 text-center text-slate-200">{footer}</p>
          </div>
        </div>
      </main>
    </div>
  )
}
