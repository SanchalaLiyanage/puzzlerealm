import { Fish, ShieldCheck, Timer, Trophy, type LucideIcon } from 'lucide-react'
import { Container } from '../../../components/layout/Container'

interface Feature {
  icon: LucideIcon
  title: string
  text: string
  tint: string
}

const features: Feature[] = [
  {
    icon: Timer,
    title: 'Race the clock',
    text: 'Every round runs on a server-controlled timer, so the pressure is real and the results are fair.',
    tint: 'from-sky-400/30 to-sky-400/0 text-sky-300',
  },
  {
    icon: Fish,
    title: 'A second chance',
    text: 'Time ran out? Count the fish in Fish Rescue and earn the opportunity to keep going.',
    tint: 'from-cyan-400/30 to-cyan-400/0 text-cyan-300',
  },
  {
    icon: Trophy,
    title: 'Climb the ranks',
    text: 'Verified scores feed weekly challenges and the leaderboard as you progress.',
    tint: 'from-gold-400/30 to-gold-400/0 text-gold-300',
  },
  {
    icon: ShieldCheck,
    title: 'Secure by design',
    text: 'Protected sessions and owner-scoped rounds keep your account and progress safe.',
    tint: 'from-violet-400/30 to-violet-400/0 text-violet-300',
  },
]

export function FeaturesSection() {
  return (
    <section aria-labelledby="features-heading" className="py-16 sm:py-24">
      <Container>
        <div className="mx-auto max-w-2xl text-center">
          <p className="text-xs font-semibold uppercase tracking-[0.3em] text-gold-400">
            Why Puzzle Realm
          </p>
          <h2
            id="features-heading"
            className="mt-4 font-display text-3xl font-extrabold tracking-tight text-white sm:text-4xl"
          >
            Simple puzzles. <span className="text-gradient-gold">Serious fun.</span>
          </h2>
          <p className="mt-4 text-slate-300">
            Easy to learn, hard to put down, and built so that every win is genuinely yours.
          </p>
        </div>

        <ul className="mt-12 grid gap-5 sm:grid-cols-2 xl:grid-cols-4">
          {features.map(({ icon: Icon, title, text, tint }, index) => (
            <li
              key={title}
              style={{ animationDelay: `${index * 80}ms` }}
              className="glass lift animate-fade-up rounded-3xl p-6 hover:border-white/25 hover:shadow-[0_20px_60px_-20px_rgba(245,185,66,0.25)]"
            >
              <span
                className={`grid size-12 place-items-center rounded-2xl bg-linear-to-b ring-1 ring-white/10 ${tint}`}
              >
                <Icon className="size-6" aria-hidden="true" />
              </span>
              <h3 className="mt-5 font-display text-lg font-bold text-white">{title}</h3>
              <p className="mt-2 text-sm leading-relaxed text-slate-300">{text}</p>
            </li>
          ))}
        </ul>
      </Container>
    </section>
  )
}
