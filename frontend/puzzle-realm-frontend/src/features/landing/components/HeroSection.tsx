import { LayoutGrid, Play } from 'lucide-react'
import { Link } from 'react-router-dom'
import heroGate from '../../../assets/landing/hero-gate.jpg'

export function HeroSection() {
  return (
    <div className="relative">
      <img
        src={heroGate}
        alt=""
        aria-hidden="true"
        fetchPriority="high"
        className="pointer-events-none absolute right-0 top-0 hidden h-full w-[60%] select-none object-cover object-left-top opacity-95 [mask-image:linear-gradient(to_right,transparent,black_30%),linear-gradient(to_bottom,black_80%,transparent)] [mask-composite:intersect] lg:block"
      />

      <div className="relative mx-auto max-w-[1600px] animate-fade-up px-5 pb-10 pt-14 sm:px-8 xl:px-[7%]">
        <p className="mb-6 flex items-center gap-4 text-[0.8rem] font-semibold uppercase tracking-[0.32em] text-slate-200">
          <span className="h-px w-12 bg-white/50" aria-hidden="true" />
          A Puzzle Gaming Experience
          <span className="hidden h-px w-12 bg-white/50 sm:block" aria-hidden="true" />
        </p>

        <h1 className="font-display text-5xl font-extrabold leading-[1.05] tracking-tight text-white sm:text-5xl xl:text-[4rem]">
          Step into
          <span className="block text-gradient-gold drop-shadow-[0_4px_24px_rgba(245,185,66,0.25)]">
            Puzzle Realm
          </span>
        </h1>

        <p className="mt-6 max-w-xl text-lg leading-snug text-slate-100">
          Play challenging puzzle games, sharpen your mind, earn rewards, and rise on the
          leaderboard.
        </p>

        <div className="mt-8 flex flex-wrap gap-4">
          <Link
            to="/play"
            className="inline-flex min-w-[11rem] items-center justify-center gap-3 rounded-xl bg-linear-to-b from-gold-300 to-gold-500 px-6 py-3 text-base font-semibold text-realm-950 shadow-[0_10px_30px_rgba(245,185,66,0.28)] transition hover:-translate-y-0.5 hover:brightness-110"
          >
            <Play className="size-6" aria-hidden="true" /> Play Now
          </Link>
          <Link
            to="/games"
            className="inline-flex min-w-[11rem] items-center justify-center gap-3 rounded-xl border border-white/80 bg-realm-950/40 px-6 py-3 text-base font-semibold text-white backdrop-blur transition hover:bg-white/10"
          >
            <LayoutGrid className="size-6" aria-hidden="true" /> Explore Games
          </Link>
        </div>
      </div>
    </div>
  )
}
