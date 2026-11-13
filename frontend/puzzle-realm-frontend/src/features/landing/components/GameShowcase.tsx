import { ArrowRight } from 'lucide-react'
import { Link } from 'react-router-dom'
import { showcaseGames, type GameShowcaseItem } from '../data'

export function GameCard({ game }: { game: GameShowcaseItem }) {
  return (
    <article
      className={`lift group relative isolate flex min-h-[15rem] overflow-hidden rounded-3xl border-2 hover:shadow-[0_24px_60px_-18px_rgba(245,185,66,0.3)] ${game.frameClass}`}
    >
      <span
        className={`absolute left-0 top-0 h-[3px] w-14 rounded-br ${game.accentClass}`}
        aria-hidden="true"
      />
      <img
        src={game.art}
        alt={game.artAlt}
        loading="lazy"
        className="absolute inset-y-0 left-0 -z-10 h-full w-[46%] object-cover object-left [mask-image:linear-gradient(to_right,black_70%,transparent)] transition duration-500 group-hover:scale-105"
      />
      <div className="ml-auto flex w-[54%] flex-col justify-center gap-3 py-6 pr-6">
        <h2 className="font-display text-2xl font-bold tracking-tight text-white">{game.title}</h2>
        <p className="text-[0.95rem] leading-snug text-slate-100/90">{game.description}</p>
        <Link
          to={game.to}
          aria-label={`Play ${game.title}`}
          className="mt-2 inline-flex w-fit items-center gap-3 rounded-full border border-white/80 px-6 py-2 text-sm font-semibold text-white transition hover:bg-white hover:text-realm-950"
        >
          Play Game <ArrowRight className="size-4" aria-hidden="true" />
        </Link>
      </div>
    </article>
  )
}

export function GameShowcase() {
  return (
    <section
      aria-labelledby="games-heading"
      className="mx-auto max-w-[1600px] px-5 sm:px-8 xl:px-[5%]"
    >
      <h2 id="games-heading" className="sr-only">
        Our games
      </h2>
      <div className="grid gap-6 md:grid-cols-2 xl:grid-cols-3">
        {showcaseGames.map((game) => (
          <GameCard key={game.id} game={game} />
        ))}
      </div>
    </section>
  )
}
