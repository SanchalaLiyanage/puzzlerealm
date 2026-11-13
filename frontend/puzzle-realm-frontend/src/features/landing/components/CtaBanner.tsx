import { ArrowRight } from 'lucide-react'
import { Link } from 'react-router-dom'
import { Container } from '../../../components/layout/Container'
import { buttonStyles } from '../../../components/ui/buttonStyles'
import { CrownIcon } from '../../../components/ui/BrandLogo'

export function CtaBanner() {
  return (
    <section aria-labelledby="cta-heading" className="pb-16 sm:pb-24">
      <Container>
        <div className="relative overflow-hidden rounded-[2rem] bg-linear-to-br from-gold-400/60 via-white/10 to-sky-400/50 p-px">
          <div className="relative overflow-hidden rounded-[calc(2rem-1px)] bg-realm-900 px-6 py-14 text-center sm:px-16">
            <div
              className="absolute -top-24 left-1/2 size-80 -translate-x-1/2 animate-glow rounded-full bg-gold-400/20 blur-[90px]"
              aria-hidden="true"
            />
            <CrownIcon className="relative mx-auto h-12 w-14 animate-float drop-shadow-[0_6px_18px_rgba(245,185,66,0.5)]" />
            <h2
              id="cta-heading"
              className="relative mt-5 font-display text-3xl font-extrabold tracking-tight text-white sm:text-4xl"
            >
              Ready to step into the <span className="text-gradient-gold">Realm</span>?
            </h2>
            <p className="relative mx-auto mt-4 max-w-xl text-slate-300">
              Create a free account, pick a puzzle and start building your streak today.
            </p>
            <div className="relative mt-8 flex flex-wrap justify-center gap-3">
              <Link to="/signup" className={buttonStyles('primary', 'lg')}>
                Create free account <ArrowRight className="size-5" aria-hidden="true" />
              </Link>
              <Link to="/games" className={buttonStyles('outline', 'lg')}>
                Browse games
              </Link>
            </div>
          </div>
        </div>
      </Container>
    </section>
  )
}
