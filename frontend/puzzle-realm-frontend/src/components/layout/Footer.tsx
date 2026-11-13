import { Link } from 'react-router-dom'
import { BrandLogo } from '../ui/BrandLogo'
import { Container } from './Container'

const columns = [
  {
    title: 'Play',
    links: [
      { label: 'Game Hub', to: '/play' },
      { label: 'All games', to: '/games' },
      { label: 'Leaderboard', to: '/leaderboard' },
    ],
  },
  {
    title: 'Realm',
    links: [
      { label: 'Events', to: '/events' },
      { label: 'About', to: '/about' },
    ],
  },
  {
    title: 'Account',
    links: [
      { label: 'Log in', to: '/login' },
      { label: 'Sign up', to: '/signup' },
      { label: 'Profile', to: '/profile' },
    ],
  },
]

export function Footer() {
  return (
    <footer className="border-t border-white/10 bg-realm-950">
      <Container className="grid gap-10 py-12 md:grid-cols-[1.4fr_2fr]">
        <div className="max-w-sm">
          <BrandLogo />
          <p className="mt-4 text-sm leading-relaxed text-slate-400">
            Solve puzzles against the clock, earn points and climb the leaderboard. Run out of time?
            Fish Rescue gives you a second chance.
          </p>
        </div>
        <nav aria-label="Footer" className="grid grid-cols-2 gap-8 sm:grid-cols-3">
          {columns.map((column) => (
            <div key={column.title}>
              <h2 className="text-xs font-semibold uppercase tracking-[0.2em] text-slate-300">
                {column.title}
              </h2>
              <ul className="mt-4 space-y-2.5">
                {column.links.map((link) => (
                  <li key={link.label}>
                    <Link
                      to={link.to}
                      className="text-sm text-slate-400 transition hover:text-gold-300"
                    >
                      {link.label}
                    </Link>
                  </li>
                ))}
              </ul>
            </div>
          ))}
        </nav>
      </Container>
      <div className="border-t border-white/10 py-5 text-center text-xs text-slate-500">
        © {new Date().getFullYear()} Puzzle Realm. All rights reserved.
      </div>
    </footer>
  )
}
