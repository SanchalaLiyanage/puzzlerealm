import { ShieldCheck } from 'lucide-react'
import { useState } from 'react'
import { toApiError } from '../../../api/httpClient'
import { ErrorMessage } from '../../../components/ui/ErrorMessage'
import { LoadingSpinner } from '../../../components/ui/LoadingSpinner'
import { buttonStyles } from '../../../components/ui/buttonStyles'
import { useChangePassword } from '../hooks/useSettings'
import {
  passwordStrength,
  validatePasswordForm,
  type PasswordErrors,
  type PasswordForm,
} from '../logic/validation'
import { PASSWORD_MAX } from '../types'
import { SettingsSection, TextField } from './controls'

const EMPTY: PasswordForm = { current: '', next: '', confirm: '' }
const METER_COLORS = ['bg-rose-400', 'bg-rose-400', 'bg-amber-400', 'bg-lime-400', 'bg-emerald-400']

export function SecuritySection() {
  const change = useChangePassword()
  const [form, setForm] = useState<PasswordForm>(EMPTY)
  const [touched, setTouched] = useState(false)
  const [serverError, setServerError] = useState<{
    field: 'current' | 'form'
    message: string
  } | null>(null)
  const [done, setDone] = useState(false)

  const errors: PasswordErrors = touched ? validatePasswordForm(form) : {}
  const strength = passwordStrength(form.next)
  const edit = (patch: Partial<PasswordForm>) => {
    setForm((value) => ({ ...value, ...patch }))
    setServerError(null)
    setDone(false)
  }

  const submit = () => {
    setTouched(true)
    if (Object.keys(validatePasswordForm(form)).length > 0) return
    change.mutate(
      { currentPassword: form.current, newPassword: form.next },
      {
        onSuccess: () => {
          setForm(EMPTY)
          setTouched(false)
          setDone(true)
        },
        onError: (error) => {
          const { code, message } = toApiError(error)
          setServerError({ field: code === 'INCORRECT_PASSWORD' ? 'current' : 'form', message })
        },
      },
    )
  }

  return (
    <SettingsSection
      id="security"
      icon={ShieldCheck}
      title="Security"
      description="Change your password. You stay signed in on this device."
    >
      <form
        noValidate
        onSubmit={(event) => {
          event.preventDefault()
          submit()
        }}
        className="max-w-xl space-y-5"
      >
        <TextField
          label="Current password"
          type="password"
          autoComplete="current-password"
          maxLength={PASSWORD_MAX}
          value={form.current}
          onChange={(current) => edit({ current })}
          error={errors.current ?? (serverError?.field === 'current' ? serverError.message : null)}
        />
        <div>
          <TextField
            label="New password"
            type="password"
            autoComplete="new-password"
            maxLength={PASSWORD_MAX}
            value={form.next}
            onChange={(next) => edit({ next })}
            error={errors.next}
            hint="At least 12 characters. A longer phrase with mixed characters is stronger."
          />
          {form.next && (
            <div className="mt-3" aria-live="polite">
              <div className="flex gap-1.5" aria-hidden="true">
                {[1, 2, 3, 4].map((step) => (
                  <span
                    key={step}
                    className={`h-1.5 flex-1 rounded-full ${strength.level >= step ? METER_COLORS[strength.level] : 'bg-white/10'}`}
                  />
                ))}
              </div>
              <p className="mt-1.5 text-xs text-slate-300">
                Strength: <strong className="text-white">{strength.label}</strong>
              </p>
            </div>
          )}
        </div>
        <TextField
          label="Confirm new password"
          type="password"
          autoComplete="new-password"
          maxLength={PASSWORD_MAX}
          value={form.confirm}
          onChange={(confirm) => edit({ confirm })}
          error={errors.confirm}
        />

        {serverError?.field === 'form' && <ErrorMessage message={serverError.message} />}
        <div className="flex flex-wrap items-center gap-4">
          <button
            type="submit"
            disabled={change.isPending}
            className={buttonStyles('primary', 'md')}
          >
            {change.isPending && <LoadingSpinner />} Update password
          </button>
          <p role="status" aria-live="polite" className="text-sm text-emerald-300 empty:hidden">
            {done ? 'Password updated.' : ''}
          </p>
        </div>
      </form>
    </SettingsSection>
  )
}
