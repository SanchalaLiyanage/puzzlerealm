import { Gift } from 'lucide-react'
import { Link } from 'react-router-dom'
import { Container } from '../../../components/layout/Container'
import { buttonStyles } from '../../../components/ui/buttonStyles'
import { EmptyState } from '../../../components/ui/EmptyState'
import { PageIntro } from '../../../components/ui/PageIntro'

export function RewardsPage() {
  return (
    <Container className="py-6">
      <PageIntro eyebrow="Rewards" title="Your rewards" description="Complete challenges to earn rewards and unlock new perks." />
      <div className="mt-10">
        <EmptyState
          icon={Gift}
          title="Nothing to claim yet"
          description="Rewards you earn from rounds and events will appear here."
          action={<Link to="/play" className={buttonStyles('primary')}>Play a round</Link>}
        />
      </div>
    </Container>
  )
}
