import { Link } from 'react-router-dom'
import { Container } from '../components/layout/Container'
import { buttonStyles } from '../components/ui/buttonStyles'

export function NotFoundPage() {
  return (
    <Container className="flex flex-col items-center py-24 text-center">
      <p className="font-display text-7xl font-extrabold text-gold-400">404</p>
      <h1 className="mt-4 font-display text-3xl font-bold text-white">
        This puzzle piece is missing
      </h1>
      <p className="mt-3 max-w-md text-slate-400">
        The page you are looking for does not exist or has moved.
      </p>
      <Link to="/" className={buttonStyles('primary', 'md', 'mt-8')}>
        Back to home
      </Link>
    </Container>
  )
}
