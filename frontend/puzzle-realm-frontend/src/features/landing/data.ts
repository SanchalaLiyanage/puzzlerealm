import { Gamepad2, Gift, Trophy, Users, type LucideIcon } from 'lucide-react'
import codebreakArt from '../../assets/landing/art-codebreak.jpg'
import fishArt from '../../assets/landing/art-fish.jpg'
import wordArt from '../../assets/landing/art-word.jpg'

export interface GameShowcaseItem {
  id: string
  title: string
  description: string
  art: string
  artAlt: string
  /** Tailwind classes that colour the card frame, glow and background. */
  frameClass: string
  /** Tailwind classes for the card's accent line. */
  accentClass: string
  to: string
}

export const showcaseGames: GameShowcaseItem[] = [
  {
    id: 'codebreak',
    title: 'CODEBREAK',
    description: 'Guess the secret code with logic and deduction.',
    art: codebreakArt,
    artAlt: 'A glowing combination padlock',
    frameClass:
      'border-sky-400/50 bg-linear-to-br from-[#0b2a45] to-[#071727] shadow-[0_0_30px_rgba(14,165,233,0.18)]',
    accentClass: 'bg-sky-400',
    to: '/play',
  },
  {
    id: 'word-scramble',
    title: 'WORD SCRAMBLE',
    description: 'Unscramble the letters and find the hidden word.',
    art: wordArt,
    artAlt: 'Wooden letter tiles spelling WORD',
    frameClass:
      'border-amber-500/50 bg-linear-to-br from-[#3a2410] to-[#1a1108] shadow-[0_0_30px_rgba(245,158,11,0.15)]',
    accentClass: 'bg-amber-400',
    to: '/play',
  },
  {
    id: 'ocean-quest',
    title: 'OCEAN QUEST',
    description: 'Dive through fish-counting missions and climb the leaderboard.',
    art: fishArt,
    artAlt: 'A clownfish swimming above coral',
    frameClass:
      'border-cyan-400/60 bg-linear-to-br from-[#0a4a5c] to-[#06202c] shadow-[0_0_30px_rgba(34,211,238,0.2)]',
    accentClass: 'bg-cyan-300',
    to: '/games/ocean-quest',
  },
]

export interface PlatformStat {
  icon: LucideIcon
  value: string
  label: string
  /** Render the value as the heading (bold line) rather than a large number. */
  emphasis?: 'value' | 'label'
}

export const platformStats: PlatformStat[] = [
  { icon: Users, value: '10K+', label: 'Players' },
  { icon: Gamepad2, value: '3', label: 'Games' },
  { icon: Trophy, value: 'Weekly Challenges', label: 'Compete & Climb', emphasis: 'label' },
  { icon: Gift, value: 'Rewards', label: 'Complete, Earn & Unlock', emphasis: 'label' },
]
