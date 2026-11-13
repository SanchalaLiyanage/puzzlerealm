import {
  Coins,
  Crown,
  Flame,
  Gift,
  Heart,
  Hourglass,
  Lock,
  ShieldCheck,
  Star,
  Trophy,
  Waves,
  type LucideProps,
} from 'lucide-react'

/** Icons arrive as stable keys from the API; an unknown key degrades to a coin instead of breaking the page. */
export function RewardIcon({ name, ...props }: { name: string } & LucideProps) {
  switch (name) {
    case 'hourglass':
      return <Hourglass {...props} />
    case 'heart':
      return <Heart {...props} />
    case 'shield':
      return <ShieldCheck {...props} />
    case 'crown':
      return <Crown {...props} />
    case 'trophy':
      return <Trophy {...props} />
    case 'flame':
      return <Flame {...props} />
    case 'star':
      return <Star {...props} />
    case 'waves':
      return <Waves {...props} />
    case 'gift':
      return <Gift {...props} />
    case 'lock':
      return <Lock {...props} />
    default:
      return <Coins {...props} />
  }
}
