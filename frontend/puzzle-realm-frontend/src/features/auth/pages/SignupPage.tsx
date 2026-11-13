import { ArrowRight, AtSign, Lock, Mail, ShieldCheck } from 'lucide-react'
import { useState, type ChangeEvent, type FormEvent } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import { toApiError, type ApiError } from '../../../api/httpClient'
import { buttonStyles } from '../../../components/ui/buttonStyles'
import { ErrorMessage } from '../../../components/ui/ErrorMessage'
import { LoadingSpinner } from '../../../components/ui/LoadingSpinner'
import { AuthInput } from '../components/AuthInput'
import { AuthLayout } from '../components/AuthLayout'
import { SocialButtons } from '../components/SocialButtons'
import { useRegister } from '../hooks/useAuth'

// These mirror the backend's RegisterRequest constraints so users get instant, accurate feedback.
const PASSWORD_MIN = 12
const PASSWORD_MAX = 72
const USERNAME_PATTERN = /^[A-Za-z0-9_]{3,32}$/

interface SignupForm {
  email: string
  username: string
  password: string
  confirmPassword: string
}

type FormErrors = Partial<Record<keyof SignupForm, string>>

function passwordStrength(password: string) {
  if (!password) return { label: 'Choose a secure password', score: 0 }
  const score = [
    password.length >= PASSWORD_MIN,
    /[A-Z]/.test(password),
    /[a-z]/.test(password),
    /\d/.test(password),
    /[^A-Za-z0-9]/.test(password),
  ].filter(Boolean).length
  return {
    label: score < 3 ? 'Weak password' : score < 5 ? 'Good password' : 'Strong password',
    score,
  }
}

function validate({ email, username, password, confirmPassword }: SignupForm): FormErrors {
  const errors: FormErrors = {}
  if (!/^\S+@\S+\.\S+$/.test(email.trim()) || email.trim().length > 254)
    errors.email = 'Enter a valid email address.'
  if (!USERNAME_PATTERN.test(username.trim()))
    errors.username = 'Use 3–32 letters, numbers or underscores.'
  if (password.length < PASSWORD_MIN)
    errors.password = `Password must be at least ${PASSWORD_MIN} characters.`
  else if (password.length > PASSWORD_MAX)
    errors.password = `Password must be at most ${PASSWORD_MAX} characters.`
  if (confirmPassword !== password) errors.confirmPassword = 'Passwords do not match.'
  return errors
}

export function SignupPage() {
  const [form, setForm] = useState<SignupForm>({
    email: '',
    username: '',
    password: '',
    confirmPassword: '',
  })
  const [submitted, setSubmitted] = useState(false)
  const location = useLocation()
  const navigate = useNavigate()
  const register = useRegister()

  const errors = submitted ? validate(form) : {}
  const strength = passwordStrength(form.password)
  const update = (field: keyof SignupForm) => (e: ChangeEvent<HTMLInputElement>) =>
    setForm((current) => ({ ...current, [field]: e.target.value }))

  const handleSubmit = (event: FormEvent) => {
    event.preventDefault()
    if (register.isPending) return
    setSubmitted(true)
    if (Object.keys(validate(form)).length > 0) return
    register.mutate(
      { email: form.email.trim(), username: form.username.trim(), password: form.password },
      { onSuccess: () => navigate('/login', { replace: true, state: location.state }) },
    )
  }

  return (
    <AuthLayout
      title="Create Account"
      subtitle="Join Puzzle Realm and start your puzzle adventure"
      footer={
        <>
          Already have an account?{' '}
          <Link
            to="/login"
            state={location.state}
            className="ml-2 font-semibold text-gold-400 hover:text-gold-300"
          >
            Log In
          </Link>
        </>
      }
    >
      <form onSubmit={handleSubmit} className="space-y-4" noValidate>
        {register.isError && <ErrorMessage message={signupMessage(toApiError(register.error))} />}
        <AuthInput
          label="Email address"
          type="email"
          icon={Mail}
          autoComplete="email"
          maxLength={254}
          value={form.email}
          onChange={update('email')}
          error={errors.email}
        />
        <AuthInput
          label="Username"
          icon={AtSign}
          autoComplete="username"
          autoCapitalize="none"
          spellCheck={false}
          maxLength={32}
          value={form.username}
          onChange={update('username')}
          error={errors.username}
        />
        <AuthInput
          label="Password"
          icon={Lock}
          password
          autoComplete="new-password"
          maxLength={PASSWORD_MAX}
          value={form.password}
          onChange={update('password')}
          error={errors.password}
          hint="Use 12+ characters, with a mix of letters, numbers and symbols."
        />
        <div className="-mt-2 px-1" aria-live="polite">
          <div className="flex gap-1.5" aria-hidden="true">
            {[1, 2, 3, 4, 5].map((step) => (
              <span
                key={step}
                className={`h-1 flex-1 rounded-full transition-colors ${step <= strength.score ? (strength.score < 3 ? 'bg-rose-400' : strength.score < 5 ? 'bg-amber-300' : 'bg-emerald-300') : 'bg-white/10'}`}
              />
            ))}
          </div>
          <p className="mt-1.5 text-xs text-slate-400">{strength.label}</p>
        </div>
        <AuthInput
          label="Confirm password"
          icon={ShieldCheck}
          password
          autoComplete="new-password"
          maxLength={PASSWORD_MAX}
          value={form.confirmPassword}
          onChange={update('confirmPassword')}
          error={errors.confirmPassword}
        />

        <button
          type="submit"
          className={buttonStyles(
            'primary',
            'lg',
            'h-[3.6rem] w-full rounded-2xl shadow-[0_12px_28px_rgba(245,185,66,0.2)] transition hover:-translate-y-0.5',
          )}
          disabled={register.isPending}
        >
          {register.isPending ? <LoadingSpinner /> : null} Sign Up{' '}
          {!register.isPending && <ArrowRight className="size-5" aria-hidden="true" />}
        </button>

        <SocialButtons />
      </form>
    </AuthLayout>
  )
}

function signupMessage({ status, message }: ApiError) {
  if (status === 429) return 'Too many attempts. Please wait a minute and try again.'
  if (status === 400)
    return message === 'The request is invalid'
      ? 'That email or username is unavailable, or a field is invalid.'
      : message
  return message
}
