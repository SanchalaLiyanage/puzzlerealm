import { createBrowserRouter, Navigate } from 'react-router-dom'
import { AdaptiveLayout } from '../components/layout/AdaptiveLayout'
import { AppLayout } from '../components/layout/AppLayout'
import { PageLayout } from '../components/layout/PageLayout'
import { AboutPage } from '../features/about/pages/AboutPage'
import { GuestRoute } from '../features/auth/components/GuestRoute'
import { ProtectedRoute } from '../features/auth/components/ProtectedRoute'
import { LoginPage } from '../features/auth/pages/LoginPage'
import { SignupPage } from '../features/auth/pages/SignupPage'
import { CodebreakPage } from '../features/codebreak/pages/CodebreakPage'
import { DashboardPage } from '../features/dashboard/pages/DashboardPage'
import { EventsPage } from '../features/events/pages/EventsPage'
import { GameLobbyPage } from '../features/game-session/pages/GameLobbyPage'
import { GamesPage } from '../features/games/pages/GamesPage'
import { OceanQuestPage } from '../features/ocean-quest/pages/OceanQuestPage'
import { OceanQuestRunPage } from '../features/ocean-quest/pages/OceanQuestRunPage'
import { LandingPage } from '../features/landing/pages/LandingPage'
import { LeaderboardPage } from '../features/leaderboard/pages/LeaderboardPage'
import { WordScramblePage } from '../features/word-scramble/pages/WordScramblePage'
import { ProfilePage } from '../features/player/pages/ProfilePage'
import { RewardsPage } from '../features/rewards/pages/RewardsPage'
import { SettingsPage } from '../features/settings/pages/SettingsPage'
import { NotFoundPage } from './NotFoundPage'

export const router = createBrowserRouter([
  // Auth screens are full-bleed and intentionally render without any site chrome.
  // Guest-only: signed-in players are redirected to the dashboard.
  {
    element: <GuestRoute />,
    children: [
      { path: 'login', element: <LoginPage /> },
      { path: 'signup', element: <SignupPage /> },
    ],
  },

  // Public marketing site.
  {
    element: <PageLayout />,
    children: [
      { index: true, element: <LandingPage /> },
      { path: 'games', element: <GamesPage /> },
      { path: 'home', element: <Navigate to="/" replace /> },
    ],
  },

  // Signed-in application shell (shared sidebar + header).
  {
    element: <ProtectedRoute />,
    children: [
      {
        element: <AppLayout />,
        children: [
          { path: 'dashboard', element: <DashboardPage /> },
          { path: 'play', element: <GameLobbyPage /> },
          { path: 'play/codebreak/:sessionId', element: <CodebreakPage /> },
          { path: 'play/word-scramble/:sessionId', element: <WordScramblePage /> },
          { path: 'games/ocean-quest', element: <OceanQuestPage /> },
          { path: 'games/ocean-quest/run/:runId', element: <OceanQuestRunPage /> },
          { path: 'rewards', element: <RewardsPage /> },
          { path: 'profile', element: <ProfilePage /> },
          { path: 'settings', element: <SettingsPage /> },
        ],
      },
    ],
  },

  // Pages available to everyone; the shell adapts to whether a player is signed in.
  {
    element: <AdaptiveLayout />,
    children: [
      { path: 'leaderboard', element: <LeaderboardPage /> },
      { path: 'events', element: <EventsPage /> },
      { path: 'about', element: <AboutPage /> },
      { path: '*', element: <NotFoundPage /> },
    ],
  },
])
