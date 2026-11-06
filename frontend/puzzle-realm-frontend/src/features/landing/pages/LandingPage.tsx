import { CtaBanner } from '../components/CtaBanner'
import { FeaturesSection } from '../components/FeaturesSection'
import { GameShowcase } from '../components/GameShowcase'
import { HeroSection } from '../components/HeroSection'
import { StatsStrip } from '../components/StatsStrip'

export function LandingPage() {
  return (
    <>
      <HeroSection />
      <GameShowcase />
      <StatsStrip />
      <FeaturesSection />
      <CtaBanner />
    </>
  )
}
