import { Clock, Fish, Gamepad2, ShieldCheck, UserPlus, type LucideIcon } from 'lucide-react'
import { Container } from '../../../components/layout/Container'
import { PageIntro } from '../../../components/ui/PageIntro'

interface Step {
  icon: LucideIcon
  title: string
  text: string
}

const steps: Step[] = [
  {
    icon: UserPlus,
    title: 'Create your identity',
    text: 'Register or log in to get a secure player profile that owns your rounds and progress.',
  },
  {
    icon: Gamepad2,
    title: 'Pick a game',
    text: 'Choose CODEBREAK or Word Scramble in the Game Hub, then select a difficulty.',
  },
  {
    icon: Clock,
    title: 'Beat the clock',
    text: 'Submit answers and get instant feedback. The server controls the timer and the rules.',
  },
  {
    icon: Fish,
    title: 'Get a second chance',
    text: 'If time runs out you may qualify for Fish Rescue and earn another attempt.',
  },
]

export function AboutPage() {
  return (
    <Container className="py-10 sm:py-14">
      <PageIntro
        eyebrow="About"
        title="Puzzle games with a fair referee"
        description="Puzzle Realm is a web-based puzzle platform where the server, not the browser, is the source of truth for secrets, timers and scores."
      />

      <section id="how-it-works" aria-labelledby="how-heading" className="mt-14">
        <h2 id="how-heading" className="font-display text-2xl font-bold text-white">
          How it works
        </h2>
        <ol className="mt-6 grid gap-5 sm:grid-cols-2 xl:grid-cols-4">
          {steps.map(({ icon: Icon, title, text }, index) => (
            <li key={title} className="lift rounded-2xl glass p-6">
              <div className="flex items-center justify-between">
                <span className="grid size-11 place-items-center rounded-xl bg-gold-400/10 text-gold-400 ring-1 ring-gold-400/30">
                  <Icon className="size-6" aria-hidden="true" />
                </span>
                <span className="text-sm font-semibold text-slate-500">0{index + 1}</span>
              </div>
              <h3 className="mt-5 font-display text-lg font-bold text-white">{title}</h3>
              <p className="mt-2 text-sm leading-relaxed text-slate-300">{text}</p>
            </li>
          ))}
        </ol>
      </section>

      <section
        aria-labelledby="fair-heading"
        className="mt-14 flex gap-5 lift rounded-2xl glass p-6 sm:p-8"
      >
        <ShieldCheck className="size-8 shrink-0 text-sky-300" aria-hidden="true" />
        <div>
          <h2 id="fair-heading" className="font-display text-xl font-bold text-white">
            Secure by design
          </h2>
          <p className="mt-2 max-w-3xl leading-relaxed text-slate-300">
            Accounts use server-side sessions with CSRF protection and hashed passwords. Round data
            is scoped to its owner, and scoring is handled by independent services reacting to game
            events.
          </p>
        </div>
      </section>
    </Container>
  )
}
