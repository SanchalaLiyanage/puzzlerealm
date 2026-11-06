/** Mirrors com.puzzlerealm.backend.oceanquest.dto.OceanQuestDtos. */

export type MissionCode = 'CORAL_FRONTIER' | 'TWILIGHT_CURRENT' | 'ABYSSAL_DEPTHS' | (string & {})
export type RunStatus = 'ACTIVE' | 'PASSED' | 'FAILED' | 'ABANDONED'
export type ChallengeStatus = 'ACTIVE' | 'SOLVED' | 'FAILED' | 'TIMED_OUT'

export interface Mission {
  code: MissionCode
  name: string
  tagline: string
  difficulty: 'EASY' | 'MEDIUM' | 'HARD'
  challengeCount: number
  secondsPerChallenge: number
  maxAttempts: number
  basePoints: number
  unlocked: boolean
  unlockRequirement?: string | null
  bestScore: number
  timesPassed: number
  activeRunId?: string | null
}

export interface Challenge {
  id: string
  number: number
  imageUrl: string
  status: ChallengeStatus
  maxAttempts: number
  attemptsUsed: number
  attemptsRemaining: number
  issuedAt: string
  deadlineAt: string
  earnedPoints: number
  /** Present only once the challenge is closed: the server never reveals it earlier. */
  revealedFishCount?: number | null
}

export interface Run {
  id: string
  missionCode: MissionCode
  missionName: string
  difficulty: 'EASY' | 'MEDIUM' | 'HARD'
  status: RunStatus
  passed: boolean
  totalChallenges: number
  finishedChallenges: number
  correctCount: number
  score: number
  currentStreak: number
  bestStreak: number
  accuracy: number
  startedAt: string
  completedAt?: string | null
  serverTime: string
  needsChallenge: boolean
  challenge?: Challenge | null
  results: Challenge[]
}

export interface AnswerRequest {
  requestId: string
  fishCount: number
}

export interface ScoreBreakdown {
  base: number
  timeBonus: number
  attemptBonus: number
  streakBonus: number
}

export interface AnswerResult {
  correct: boolean
  challengeStatus: ChallengeStatus
  attemptsRemaining: number
  pointsEarned: number
  breakdown?: ScoreBreakdown | null
  revealedFishCount?: number | null
  run: Run
}

export interface Achievement {
  code: string
  title: string
  description: string
  unlocked: boolean
  unlockedAt?: string | null
}

export interface Stats {
  missionsPlayed: number
  missionsPassed: number
  challengesAttempted: number
  challengesSolved: number
  accuracy: number
  totalPoints: number
  bestStreak: number
  achievements: Achievement[]
}

export interface LeaderboardEntry {
  rank: number
  displayName: string
  score: number
}

export interface HistoryEntry {
  runId: string
  missionCode: MissionCode
  missionName: string
  status: RunStatus
  score: number
  correctCount: number
  totalChallenges: number
  bestStreak: number
  completedAt: string
}
