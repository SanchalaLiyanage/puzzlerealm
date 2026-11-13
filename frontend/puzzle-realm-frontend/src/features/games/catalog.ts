import { CaseSensitive, Fish, KeyRound, Waves, type LucideIcon } from 'lucide-react'

export type Difficulty = 'Easy' | 'Medium' | 'Hard'

export interface GameDefinition {
  id: 'codebreak' | 'word-scramble' | 'ocean-quest' | 'fish-rescue'
  /** Backend game type, present only for games that can be started from the lobby. */
  gameType?: 'CODEBREAK' | 'WORD_SCRAMBLE'
  name: string
  kind: 'Primary game' | 'Mission game' | 'Recovery game'
  icon: LucideIcon
  summary: string
  howItWorks: string[]
  /** Accent colour classes, kept here so every page themes a game identically. */
  accent: { text: string; border: string; glow: string }
  /** Published rules per difficulty; recovery games leave this undefined. */
  rules?: { difficulty: Difficulty; detail: string }[]
}

export const games: GameDefinition[] = [
  {
    id: 'codebreak',
    gameType: 'CODEBREAK',
    name: 'CODEBREAK',
    kind: 'Primary game',
    icon: KeyRound,
    summary: 'Crack a secret numeric code using logical deduction.',
    howItWorks: [
      'The server generates a secret code of unique digits and keeps it hidden.',
      'Submit a guess and learn which digits are in the right position and which exist elsewhere.',
      'Solve it before you run out of attempts or time.',
    ],
    accent: {
      text: 'text-sky-300',
      border: 'border-sky-400/40',
      glow: 'hover:shadow-[0_0_40px_rgba(14,165,233,0.18)]',
    },
    rules: [
      { difficulty: 'Easy', detail: '3 digits · 8 attempts' },
      { difficulty: 'Medium', detail: '4 digits · 7 attempts' },
      { difficulty: 'Hard', detail: '5 digits · 6 attempts' },
    ],
  },
  {
    id: 'word-scramble',
    gameType: 'WORD_SCRAMBLE',
    name: 'Word Scramble',
    kind: 'Primary game',
    icon: CaseSensitive,
    summary: 'Rearrange scrambled letters to discover the hidden word.',
    howItWorks: [
      'Each round gives you a shuffled word chosen by the server.',
      'Submit your answer within the attempt limit and the clock.',
      'Faster, cleaner solves earn more points.',
    ],
    accent: {
      text: 'text-amber-300',
      border: 'border-amber-400/40',
      glow: 'hover:shadow-[0_0_40px_rgba(245,158,11,0.18)]',
    },
    rules: [
      { difficulty: 'Easy', detail: '3–4 letters · 5 attempts · 2:00' },
      { difficulty: 'Medium', detail: '5–6 letters · 4 attempts · 1:30' },
      { difficulty: 'Hard', detail: '7–9 letters · 3 attempts · 1:00' },
    ],
  },
  {
    id: 'ocean-quest',
    name: 'Ocean Quest',
    kind: 'Mission game',
    icon: Waves,
    summary: 'Count the fish in live pictures across three ever-deeper missions.',
    howItWorks: [
      'Pick a mission: Coral Frontier, Twilight Current or Abyssal Depths.',
      'Each picture comes from the external Fish API; count the fish before the server clock runs out.',
      'Clear a mission to unlock the next and climb the leaderboard.',
    ],
    accent: {
      text: 'text-cyan-300',
      border: 'border-cyan-400/40',
      glow: 'hover:shadow-[0_0_40px_rgba(34,211,238,0.2)]',
    },
    rules: [
      { difficulty: 'Easy', detail: '5 pictures · 3 tries · 0:45 each' },
      { difficulty: 'Medium', detail: '7 pictures · 2 tries · 0:35 each' },
      { difficulty: 'Hard', detail: '10 pictures · 1 try · 0:25 each' },
    ],
  },
  {
    id: 'fish-rescue',
    name: 'Fish Rescue',
    kind: 'Recovery game',
    icon: Fish,
    summary: 'Out of time? Count the fish to earn another chance.',
    howItWorks: [
      'Unlocked when a round times out, subject to the recovery rules.',
      'Count the fish in the image supplied by an external service.',
      'A correct answer can grant you extra time.',
    ],
    accent: {
      text: 'text-cyan-300',
      border: 'border-cyan-400/40',
      glow: 'hover:shadow-[0_0_40px_rgba(34,211,238,0.2)]',
    },
  },
]

export const difficulties: Difficulty[] = ['Easy', 'Medium', 'Hard']
