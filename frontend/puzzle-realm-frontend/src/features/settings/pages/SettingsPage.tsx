import { Settings } from 'lucide-react'
import { toApiError } from '../../../api/httpClient'
import { Container } from '../../../components/layout/Container'
import { ErrorMessage } from '../../../components/ui/ErrorMessage'
import { LoadingSpinner } from '../../../components/ui/LoadingSpinner'
import { useAuth } from '../../auth/hooks/useAuth'
import { usePlayerProfile } from '../../player/hooks/usePlayerProfile'
import { DataSection } from '../components/DataSection'
import { PreferencesForm } from '../components/PreferencesForm'
import { ProfileSection } from '../components/ProfileSection'
import { SecuritySection } from '../components/SecuritySection'
import { SettingsNav } from '../components/SettingsNav'
import { useSettings } from '../hooks/useSettings'

export function SettingsPage() {
  const { data: user } = useAuth()
  const profile = usePlayerProfile()
  const settings = useSettings()
  if (!user) return null

  return (
    <Container className="py-8 sm:py-10">
      <header className="flex items-center gap-4">
        <Settings
          className="size-12 shrink-0 text-gold-400 sm:size-14"
          strokeWidth={1.5}
          aria-hidden="true"
        />
        <div>
          <h1 className="font-display text-3xl font-extrabold tracking-tight text-white sm:text-4xl">
            Settings
          </h1>
          <p className="mt-1 text-slate-300">
            Manage your profile, preferences, privacy and security.
          </p>
        </div>
      </header>

      <div className="mt-8 grid gap-6 lg:grid-cols-[13rem_minmax(0,1fr)]">
        <SettingsNav />
        <div className="min-w-0 space-y-6">
          {profile.isPending ? (
            <div className="flex items-center gap-3 text-slate-300">
              <LoadingSpinner /> Loading your profile…
            </div>
          ) : profile.error ? (
            <div className="space-y-3">
              <ErrorMessage message={toApiError(profile.error).message} />
              <button
                type="button"
                onClick={() => void profile.refetch()}
                className="rounded-xl border border-white/15 px-4 py-2 text-sm font-semibold text-white hover:bg-white/10"
              >
                Try again
              </button>
            </div>
          ) : (
            <ProfileSection
              displayName={profile.data.displayName}
              avatarKey={profile.data.avatarKey}
              avatarUrl={profile.data.avatarUrl}
              username={user.username}
              email={user.email}
            />
          )}

          {settings.isPending ? (
            <div className="flex items-center gap-3 text-slate-300">
              <LoadingSpinner /> Loading your preferences…
            </div>
          ) : settings.error || !settings.data ? (
            <div className="space-y-3">
              <ErrorMessage message={toApiError(settings.error).message} />
              <button
                type="button"
                onClick={() => void settings.refetch()}
                className="rounded-xl border border-white/15 px-4 py-2 text-sm font-semibold text-white hover:bg-white/10"
              >
                Try again
              </button>
            </div>
          ) : (
            <PreferencesForm saved={settings.data} />
          )}

          <SecuritySection />
          <DataSection user={user} profile={profile.data} settings={settings.data} />
        </div>
      </div>
    </Container>
  )
}
