import { ArrowRight, Lock, Mail } from 'lucide-react'
import { useState, type FormEvent } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import { toApiError, type ApiError } from '../../../api/httpClient'
import { buttonStyles } from '../../../components/ui/buttonStyles'
import { ErrorMessage } from '../../../components/ui/ErrorMessage'
import { LoadingSpinner } from '../../../components/ui/LoadingSpinner'
import { AuthInput } from '../components/AuthInput'
import { AuthLayout } from '../components/AuthLayout'
import { SocialButtons } from '../components/SocialButtons'
import { useLogin } from '../hooks/useAuth'
import { resolvePostAuthPath } from '../utils/redirect'

export function LoginPage() {
  const [identifier, setIdentifier] = useState('')
  const [password, setPassword] = useState('')
  const location = useLocation()
  const navigate = useNavigate()
  const login = useLogin()

  const handleSubmit = (event: FormEvent) => {
    event.preventDefault()
    if (login.isPending) return
    login.mutate(
      { identifier: identifier.trim(), password },
      { onSuccess: () => navigate(resolvePostAuthPath(location.state), { replace: true }) },
    )
  }

  return (
    <AuthLayout
      title="Welcome Back"
      subtitle="Sign in to continue your puzzle adventure"
      footer={<>Don’t have an account? <Link to="/signup" state={location.state} className="ml-2 font-semibold text-gold-400 hover:text-gold-300">Sign Up</Link></>}
    >
      <form onSubmit={handleSubmit} className="space-y-5" noValidate>
        {login.isError && <ErrorMessage message={loginMessage(toApiError(login.error))} />}
        <AuthInput label="Email or username" icon={Mail} autoComplete="username" autoCapitalize="none" spellCheck={false} maxLength={254} required value={identifier} onChange={(e) => setIdentifier(e.target.value)} />
        <AuthInput label="Password" icon={Lock} password autoComplete="current-password" maxLength={72} required value={password} onChange={(e) => setPassword(e.target.value)} />

        <button type="submit" className={buttonStyles('primary', 'lg', 'h-[3.4rem] w-full rounded-full')} disabled={login.isPending || !identifier.trim() || !password}>
          {login.isPending ? <LoadingSpinner /> : null} Log In {!login.isPending && <ArrowRight className="size-5" aria-hidden="true" />}
        </button>

        <SocialButtons />
      </form>
    </AuthLayout>
  )
}

function loginMessage({ status, code, message }: ApiError) {
  if (status === 401 || code === 'INVALID_CREDENTIALS') return 'Incorrect email/username or password.'
  if (status === 429) return 'Too many attempts. Please wait a minute and try again.'
  return message
}
