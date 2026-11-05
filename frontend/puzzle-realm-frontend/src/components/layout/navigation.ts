import { CalendarDays, ChartNoAxesColumn, Gamepad2, Gift, LayoutDashboard, Settings, UserRound, type LucideIcon } from 'lucide-react'

export interface AppNavItem {
  label: string
  to: string
  icon: LucideIcon
}

/** Single source of truth for the signed-in navigation, consumed by the sidebar. */
export const primaryNav: AppNavItem[] = [
  { label: 'Dashboard', to: '/dashboard', icon: LayoutDashboard },
  { label: 'Play Games', to: '/play', icon: Gamepad2 },
  { label: 'Leaderboard', to: '/leaderboard', icon: ChartNoAxesColumn },
  { label: 'Events', to: '/events', icon: CalendarDays },
  { label: 'Rewards', to: '/rewards', icon: Gift },
]

export const secondaryNav: AppNavItem[] = [
  { label: 'Profile', to: '/profile', icon: UserRound },
  { label: 'Settings', to: '/settings', icon: Settings },
]
