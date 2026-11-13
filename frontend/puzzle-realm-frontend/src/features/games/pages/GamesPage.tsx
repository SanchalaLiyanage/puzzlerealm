import { ArrowRight } from 'lucide-react'
import { Link } from 'react-router-dom'
import { Container } from '../../../components/layout/Container'
import { buttonStyles } from '../../../components/ui/buttonStyles'
import { PageIntro } from '../../../components/ui/PageIntro'
import { games } from '../catalog'

const destination = (id: string) =>
  id === 'fish-rescue' ? '/about' : id === 'ocean-quest' ? '/games/ocean-quest' : '/play'

export function GamesPage() {
  return (
    <Container className="py-10 sm:py-14">
      <PageIntro
        eyebrow="Game library"
        title="Choose your challenge"
        description="Two puzzle games, the Ocean Quest missions and a recovery game. Learn the rules, then jump in."
      />

      <div className="mt-12 grid gap-6 md:grid-cols-2 xl:grid-cols-4">
        {games.map(({ id, name, kind, icon: Icon, summary, howItWorks, accent, rules }) => (
          <article
            key={id}
            className={`lift flex flex-col rounded-3xl border glass p-7 ${accent.border} ${accent.glow}`}
          >
            <div className="flex items-center justify-between">
              <span
                className={`grid size-14 place-items-center rounded-2xl bg-white/5 ring-1 ring-white/10 ${accent.text}`}
              >
                <Icon className="size-7" aria-hidden="true" />
              </span>
              <span className="rounded-full border border-white/15 px-3 py-1 text-xs font-medium text-slate-300">
                {kind}
              </span>
            </div>

            <h2 className="mt-6 font-display text-2xl font-bold text-white">{name}</h2>
            <p className="mt-2 text-slate-300">{summary}</p>

            <ol className="mt-6 space-y-3 text-sm text-slate-300">
              {howItWorks.map((step, index) => (
                <li key={step} className="flex gap-3">
                  <span
                    className={`mt-0.5 grid size-5 shrink-0 place-items-center rounded-full bg-white/5 text-xs font-bold ${accent.text}`}
                  >
                    {index + 1}
                  </span>
                  {step}
                </li>
              ))}
            </ol>

            {rules && (
              <dl className="mt-6 divide-y divide-white/10 rounded-xl border border-white/10 text-sm">
                {rules.map(({ difficulty, detail }) => (
                  <div key={difficulty} className="flex justify-between px-4 py-2.5">
                    <dt className="font-semibold text-white">{difficulty}</dt>
                    <dd className="text-slate-300">{detail}</dd>
                  </div>
                ))}
              </dl>
            )}

            <Link to={destination(id)} className={buttonStyles('outline', 'md', 'mt-8 w-fit')}>
              {id === 'fish-rescue'
                ? 'See how recovery works'
                : id === 'ocean-quest'
                  ? 'Start diving'
                  : 'Play now'}{' '}
              <ArrowRight className="size-4" aria-hidden="true" />
            </Link>
          </article>
        ))}
      </div>
    </Container>
  )
}
