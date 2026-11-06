export type AuthUser = {
  userId: string
  username: string
  email: string
  playerId: string
  displayName: string
  role: 'PLAYER' | 'ADMIN'
}

export type SocialProvider = 'google'

export type LoginRequest = { identifier: string; password: string }
export type RegisterRequest = { email: string; username: string; password: string }
