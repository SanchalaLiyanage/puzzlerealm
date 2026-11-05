import { Trophy } from 'lucide-react'
import { Link } from 'react-router-dom'
import { Container } from '../../../components/layout/Container'
import { buttonStyles } from '../../../components/ui/buttonStyles'
import { EmptyState } from '../../../components/ui/EmptyState'
import { PageIntro } from '../../../components/ui/PageIntro'

export function LeaderboardPage() {
  return (
    <Container className="py-10 sm:py-14">
      <PageIntro
        eyebrow="Rankings"
        title="Leaderboard"
        description="Scores are calculated on the server from verified rounds, so every rank is earned fairly."
      />
      <div className="mt-12">
        <EmptyState
          icon={Trophy}
          title="Rankings are on their way"
          description="Play rounds to earn points. The leaderboard will list the top players here once scoring data is connected."
          action={<Link to="/play" className={buttonStyles('primary')}>Start playing</Link>}
        />
      </div>
    </Container>
  )
}
