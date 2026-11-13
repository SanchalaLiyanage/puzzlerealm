import { Anchor, Fish, Sunset, Waves, type LucideIcon } from 'lucide-react'

export interface MissionTheme {
  icon: LucideIcon
  depth: string
  /** Tailwind classes for the card frame and the accent line; shared so every screen themes a mission identically. */
  frame: string
  accent: string
  text: string
}

const themes: Record<string, MissionTheme> = {
  CORAL_FRONTIER: {
    icon: Waves,
    depth: '0 – 30 m',
    frame: 'border-cyan-400/40 from-[#0a3f52] to-[#06202c]',
    accent: 'bg-cyan-300',
    text: 'text-cyan-300',
  },
  TWILIGHT_CURRENT: {
    icon: Sunset,
    depth: '30 – 200 m',
    frame: 'border-indigo-400/40 from-[#14274f] to-[#0a1328]',
    accent: 'bg-indigo-300',
    text: 'text-indigo-300',
  },
  ABYSSAL_DEPTHS: {
    icon: Anchor,
    depth: '200 m +',
    frame: 'border-gold-400/40 from-[#2a1f0e] to-[#0b0a10]',
    accent: 'bg-gold-400',
    text: 'text-gold-400',
  },
}

const fallback: MissionTheme = {
  icon: Fish,
  depth: 'Open water',
  frame: 'border-white/15 from-[#0b1b2d] to-[#06121f]',
  accent: 'bg-slate-300',
  text: 'text-slate-300',
}

export const missionTheme = (code: string): MissionTheme => themes[code] ?? fallback

export const difficultyLabel = (d: string) => d.charAt(0) + d.slice(1).toLowerCase()
