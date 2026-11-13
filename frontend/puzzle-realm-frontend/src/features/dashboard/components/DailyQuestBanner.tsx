import { ArrowRight, CalendarCheck } from 'lucide-react'
import { Link } from 'react-router-dom'
import questArt from '../../../assets/landing/dash-quest.jpg'
import { buttonStyles } from '../../../components/ui/buttonStyles'

export function DailyQuestBanner() {
  return (
    <section
      aria-labelledby="quest-heading"
      className="relative isolate overflow-hidden rounded-3xl border border-sky-300/30 bg-realm-900 shadow-[0_0_40px_-12px_rgba(56,189,248,0.3)]"
    >
      <img
        src={questArt}
        alt=""
        aria-hidden="true"
        className="absolute inset-y-0 right-0 -z-10 hidden h-full w-[68%] object-cover object-right [mask-image:linear-gradient(to_right,transparent,black_35%)] md:block"
      />
      <div className="max-w-lg p-7 sm:p-9">
        <p className="flex items-center gap-3 text-xs font-semibold uppercase tracking-[0.28em] text-slate-200">
          <CalendarCheck className="size-5 text-gold-400" aria-hidden="true" /> Today’s Challenge
        </p>
        <h2
          id="quest-heading"
          className="mt-3 font-display text-3xl font-bold tracking-tight text-white"
        >
          Daily Puzzle Quest
        </h2>
        <p className="mt-3 text-slate-200">
          Complete today’s challenge, earn bonus points and climb higher on the leaderboard.
        </p>
        <Link to="/play" className={buttonStyles('primary', 'lg', 'mt-6 rounded-full')}>
          Play Now <ArrowRight className="size-5" aria-hidden="true" />
        </Link>
      </div>
    </section>
  )
}
