import { Settings } from 'lucide-react'
import { Container } from '../../../components/layout/Container'
import { EmptyState } from '../../../components/ui/EmptyState'
import { PageIntro } from '../../../components/ui/PageIntro'

export function SettingsPage() {
  return (
    <Container className="py-6">
      <PageIntro eyebrow="Settings" title="Preferences" description="Manage how Puzzle Realm looks and behaves for you." />
      <div className="mt-10">
        <EmptyState icon={Settings} title="Settings are coming soon" description="Profile and avatar editing will be available here once the player settings flow is connected." />
      </div>
    </Container>
  )
}
