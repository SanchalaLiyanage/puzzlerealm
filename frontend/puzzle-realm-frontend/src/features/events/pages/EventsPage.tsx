import { CalendarDays } from 'lucide-react'
import { Link } from 'react-router-dom'
import { Container } from '../../../components/layout/Container'
import { buttonStyles } from '../../../components/ui/buttonStyles'
import { EmptyState } from '../../../components/ui/EmptyState'
import { PageIntro } from '../../../components/ui/PageIntro'

export function EventsPage() {
  return (
    <Container className="py-10 sm:py-14">
      <PageIntro
        eyebrow="Challenges"
        title="Events"
        description="Weekly challenges and seasonal competitions will be announced here."
      />
      <div className="mt-12">
        <EmptyState
          icon={CalendarDays}
          title="No events scheduled yet"
          description="Check back soon. In the meantime, sharpen your skills in the Game Hub."
          action={
            <Link to="/games" className={buttonStyles('outline')}>
              Browse games
            </Link>
          }
        />
      </div>
    </Container>
  )
}
