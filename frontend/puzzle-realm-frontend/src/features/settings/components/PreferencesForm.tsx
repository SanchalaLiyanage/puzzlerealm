import { Bell, Eye, Gamepad2, Palette, RotateCcw } from 'lucide-react'
import { useEffect, useState } from 'react'
import { toApiError } from '../../../api/httpClient'
import { ErrorMessage } from '../../../components/ui/ErrorMessage'
import { LoadingSpinner } from '../../../components/ui/LoadingSpinner'
import { buttonStyles } from '../../../components/ui/buttonStyles'
import { useResetPreferences, useSavePreferences } from '../hooks/useSettings'
import { applyAppearance } from '../logic/appearance'
import { samePreferences } from '../logic/validation'
import type { DifficultyPreference, PlayerSettings, Preferences, TextSize } from '../types'
import { SegmentedControl, SettingsSection, Toggle } from './controls'

const TEXT_SIZES: { value: TextSize; label: string }[] = [
  { value: 'SMALL', label: 'Small' },
  { value: 'MEDIUM', label: 'Default' },
  { value: 'LARGE', label: 'Large' },
]

const DIFFICULTIES: { value: DifficultyPreference; label: string }[] = [
  { value: 'EASY', label: 'Easy' },
  { value: 'MEDIUM', label: 'Medium' },
  { value: 'HARD', label: 'Hard' },
]

const toPreferences = ({
  appearance,
  gameplay,
  notifications,
  privacy,
}: PlayerSettings): Preferences => ({ appearance, gameplay, notifications, privacy })

/**
 * The four preference groups share one draft and one save, so the server always receives a complete, consistent
 * document. Appearance changes preview live and snap back if the player leaves without saving.
 */
export function PreferencesForm({ saved }: { saved: PlayerSettings }) {
  const save = useSavePreferences()
  const reset = useResetPreferences()
  const [draft, setDraft] = useState<Preferences | null>(null)
  const [confirmReset, setConfirmReset] = useState(false)
  const [notice, setNotice] = useState<string | null>(null)

  const savedPreferences = toPreferences(saved)
  const value = draft ?? savedPreferences
  const dirty = draft !== null && !samePreferences(draft, savedPreferences)

  const { textSize, reducedMotion } = value.appearance
  const { textSize: savedTextSize, reducedMotion: savedReducedMotion } = saved.appearance
  useEffect(() => {
    applyAppearance({ textSize, reducedMotion })
    return () => applyAppearance({ textSize: savedTextSize, reducedMotion: savedReducedMotion })
  }, [textSize, reducedMotion, savedTextSize, savedReducedMotion])

  useEffect(() => {
    if (!dirty) return
    const warn = (event: BeforeUnloadEvent) => event.preventDefault()
    window.addEventListener('beforeunload', warn)
    return () => window.removeEventListener('beforeunload', warn)
  }, [dirty])

  const edit = (next: Preferences) => {
    setDraft(next)
    setNotice(null)
  }
  const busy = save.isPending || reset.isPending

  const onSave = () => {
    if (!draft) return
    save.mutate(draft, {
      onSuccess: () => {
        setDraft(null)
        setNotice('Preferences saved.')
      },
    })
  }
  const onReset = () => {
    reset.mutate(undefined, {
      onSuccess: () => {
        setDraft(null)
        setConfirmReset(false)
        setNotice('Preferences restored to defaults.')
      },
    })
  }

  return (
    <>
      <SettingsSection
        id="appearance"
        icon={Palette}
        title="Appearance"
        description="Make the interface comfortable to read and easy on the eyes."
      >
        <div className="divide-y divide-white/10">
          <SegmentedControl
            legend="Text size"
            description="Scales all text and spacing across the app."
            value={value.appearance.textSize}
            options={TEXT_SIZES}
            onChange={(next) =>
              edit({ ...value, appearance: { ...value.appearance, textSize: next } })
            }
          />
          <Toggle
            label="Reduce motion"
            description="Turns off animations and transitions. Also applied automatically if your device asks for it."
            checked={value.appearance.reducedMotion}
            onChange={(next) =>
              edit({ ...value, appearance: { ...value.appearance, reducedMotion: next } })
            }
          />
        </div>
      </SettingsSection>

      <SettingsSection
        id="gameplay"
        icon={Gamepad2}
        title="Gameplay"
        description="Defaults that save you a click every time you play."
      >
        <SegmentedControl
          legend="Preferred difficulty"
          description="Pre-selected in the game lobby. You can still change it for any round."
          value={value.gameplay.preferredDifficulty}
          options={DIFFICULTIES}
          onChange={(next) => edit({ ...value, gameplay: { preferredDifficulty: next } })}
        />
      </SettingsSection>

      <SettingsSection
        id="notifications"
        icon={Bell}
        title="Notifications"
        description="Choose what Puzzle Realm is allowed to tell you about."
      >
        <div className="divide-y divide-white/10">
          <Toggle
            label="Reward alerts"
            description="When you unlock an achievement or have enough points for a new reward."
            checked={value.notifications.rewardAlerts}
            onChange={(next) =>
              edit({ ...value, notifications: { ...value.notifications, rewardAlerts: next } })
            }
          />
          <Toggle
            label="Leaderboard updates"
            description="When another player passes you or you climb the board."
            checked={value.notifications.leaderboardAlerts}
            onChange={(next) =>
              edit({ ...value, notifications: { ...value.notifications, leaderboardAlerts: next } })
            }
          />
          <Toggle
            label="Weekly summary"
            description="A short recap of your games, points and rank every week."
            checked={value.notifications.weeklyDigest}
            onChange={(next) =>
              edit({ ...value, notifications: { ...value.notifications, weeklyDigest: next } })
            }
          />
        </div>
      </SettingsSection>

      <SettingsSection
        id="privacy"
        icon={Eye}
        title="Privacy"
        description="Control what other players can see about you."
      >
        <Toggle
          label="Show me on leaderboards"
          description="When off, you are hidden from every leaderboard. Your own scores and rewards are unaffected."
          checked={value.privacy.showOnLeaderboard}
          onChange={(next) => edit({ ...value, privacy: { showOnLeaderboard: next } })}
        />
      </SettingsSection>

      <div className="flex flex-wrap items-center justify-between gap-3 text-sm">
        {confirmReset ? (
          <div
            role="group"
            aria-label="Confirm restore defaults"
            className="flex flex-wrap items-center gap-3"
          >
            <span className="text-slate-200">Restore every preference to its default?</span>
            <button
              type="button"
              disabled={busy}
              onClick={onReset}
              className={buttonStyles('primary', 'md')}
            >
              {reset.isPending && <LoadingSpinner />} Yes, restore
            </button>
            <button
              type="button"
              disabled={busy}
              onClick={() => setConfirmReset(false)}
              className={buttonStyles('ghost', 'md')}
            >
              Cancel
            </button>
          </div>
        ) : (
          <button
            type="button"
            disabled={busy}
            onClick={() => setConfirmReset(true)}
            className={buttonStyles('ghost', 'md')}
          >
            <RotateCcw className="size-4" aria-hidden="true" /> Restore defaults
          </button>
        )}
        <p role="status" aria-live="polite" className="text-emerald-300 empty:hidden">
          {notice}
        </p>
      </div>
      {(save.error || reset.error) && (
        <ErrorMessage message={toApiError(save.error ?? reset.error).message} />
      )}

      {dirty && (
        <div
          role="region"
          aria-label="Unsaved changes"
          className="sticky bottom-4 z-20 flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-gold-400/40 bg-realm-900/95 px-5 py-3 shadow-2xl backdrop-blur-xl"
        >
          <p className="text-sm font-semibold text-white">You have unsaved changes</p>
          <div className="flex gap-3">
            <button
              type="button"
              disabled={busy}
              onClick={() => {
                setDraft(null)
                save.reset()
              }}
              className={buttonStyles('ghost', 'md')}
            >
              Discard
            </button>
            <button
              type="button"
              disabled={busy}
              onClick={onSave}
              className={buttonStyles('primary', 'md')}
            >
              {save.isPending && <LoadingSpinner />} Save changes
            </button>
          </div>
        </div>
      )}
    </>
  )
}
