import { UserRound } from 'lucide-react'
import { useState } from 'react'
import { toApiError } from '../../../api/httpClient'
import { ErrorMessage } from '../../../components/ui/ErrorMessage'
import { LoadingSpinner } from '../../../components/ui/LoadingSpinner'
import { buttonStyles } from '../../../components/ui/buttonStyles'
import { PlayerAvatar } from '../../leaderboard/components/PlayerAvatar'
import { useUpdateProfile } from '../../player/hooks/useUpdateProfile'
import { validateDisplayName } from '../logic/validation'
import { AVATARS, DISPLAY_NAME_MAX } from '../types'
import { SettingsSection, TextField } from './controls'

interface ProfileSectionProps {
  displayName: string
  avatarKey: string
  /** Uploaded picture (managed on the Profile page); shown in the preview instead of the built-in avatar. */
  avatarUrl?: string
  username: string
  email: string
}

/** Identity edits save on their own (they touch the profile, not the preferences document). */
export function ProfileSection({
  displayName,
  avatarKey,
  avatarUrl,
  username,
  email,
}: ProfileSectionProps) {
  const update = useUpdateProfile()
  const [name, setName] = useState<string | null>(null)
  const [avatar, setAvatar] = useState<string | null>(null)
  const [saved, setSaved] = useState(false)

  const currentName = name ?? displayName
  const currentAvatar = avatar ?? avatarKey
  const validation = validateDisplayName(currentName)
  const dirty = currentName.trim() !== displayName || currentAvatar !== avatarKey

  const submit = () => {
    if (validation || !dirty) return
    setSaved(false)
    update.mutate(
      { displayName: currentName.trim(), avatarKey: currentAvatar },
      {
        onSuccess: () => {
          setName(null)
          setAvatar(null)
          setSaved(true)
        },
      },
    )
  }

  return (
    <SettingsSection
      id="profile"
      icon={UserRound}
      title="Profile"
      description="How other players see you on leaderboards and in the app."
    >
      <form
        noValidate
        onSubmit={(event) => {
          event.preventDefault()
          submit()
        }}
        className="grid gap-6 lg:grid-cols-[auto_minmax(0,1fr)]"
      >
        <div className="flex items-center gap-4 lg:flex-col lg:items-start">
          <PlayerAvatar
            name={currentName.trim() || displayName}
            avatarKey={currentAvatar}
            imageUrl={avatarUrl}
            size="lg"
          />
          <p className="text-sm text-slate-400">
            @{username}
            <br />
            {email}
          </p>
        </div>

        <div className="space-y-5">
          <TextField
            label="Display name"
            value={currentName}
            onChange={(value) => {
              setName(value)
              setSaved(false)
            }}
            maxLength={DISPLAY_NAME_MAX + 8}
            autoComplete="nickname"
            error={dirty ? validation : null}
            hint="3 to 32 characters. Your username stays the same."
          />

          <fieldset>
            <legend className="text-sm font-semibold text-white">Avatar</legend>
            <div className="mt-2 flex flex-wrap gap-3">
              {AVATARS.map(({ key, label }) => (
                <label key={key} className="cursor-pointer">
                  <input
                    type="radio"
                    name="avatar"
                    value={key}
                    checked={currentAvatar === key}
                    onChange={() => {
                      setAvatar(key)
                      setSaved(false)
                    }}
                    className="peer sr-only"
                  />
                  <span className="flex flex-col items-center gap-1.5 rounded-2xl border border-white/15 p-3 text-xs font-semibold text-slate-300 transition peer-checked:border-gold-400 peer-checked:bg-gold-400/10 peer-checked:text-white peer-focus-visible:outline-2 peer-focus-visible:outline-gold-400 hover:bg-white/5">
                    <PlayerAvatar name={currentName.trim() || displayName} avatarKey={key} />
                    {label}
                  </span>
                </label>
              ))}
            </div>
          </fieldset>

          {update.error && <ErrorMessage message={toApiError(update.error).message} />}
          <div className="flex flex-wrap items-center gap-4">
            <button
              type="submit"
              disabled={!dirty || Boolean(validation) || update.isPending}
              className={buttonStyles('primary', 'md')}
            >
              {update.isPending && <LoadingSpinner />} Save profile
            </button>
            <p role="status" aria-live="polite" className="text-sm text-emerald-300 empty:hidden">
              {saved ? 'Profile updated.' : ''}
            </p>
          </div>
        </div>
      </form>
    </SettingsSection>
  )
}
