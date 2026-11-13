import { useSocialProviders } from '../hooks/useAuth'
import { startSocialLogin } from '../utils/socialLogin'
import type { SocialProvider } from '../types'

function GoogleLogo() {
  return (
    <svg viewBox="0 0 48 48" className="size-5" aria-hidden="true">
      <path
        fill="#EA4335"
        d="M24 9.5c3.5 0 6.6 1.2 9.1 3.6l6.8-6.8C35.8 2.4 30.3 0 24 0 14.6 0 6.5 5.4 2.6 13.2l7.9 6.1C12.4 13.6 17.7 9.5 24 9.5z"
      />
      <path
        fill="#4285F4"
        d="M46.5 24.5c0-1.6-.1-3.1-.4-4.5H24v9h12.7c-.6 3-2.3 5.5-4.8 7.2l7.5 5.8c4.4-4.1 7.1-10.1 7.1-17.5z"
      />
      <path
        fill="#FBBC05"
        d="M10.5 28.7a14.5 14.5 0 0 1 0-9.4l-7.9-6.1a24 24 0 0 0 0 21.6l7.9-6.1z"
      />
      <path
        fill="#34A853"
        d="M24 48c6.5 0 11.9-2.1 15.9-5.8l-7.5-5.8c-2.1 1.4-4.8 2.3-8.4 2.3-6.3 0-11.6-4.1-13.5-9.8l-7.9 6.1C6.5 42.6 14.6 48 24 48z"
      />
    </svg>
  )
}

const buttonClass =
  'flex h-12 items-center justify-center gap-3 rounded-2xl border border-white/15 bg-white/[0.03] px-4 text-sm font-medium text-white transition enabled:hover:-translate-y-0.5 enabled:hover:border-sky-200/50 enabled:hover:bg-white/10 disabled:cursor-not-allowed disabled:opacity-60'

const PROVIDERS: { id: SocialProvider; label: string; Logo: () => React.JSX.Element }[] = [
  { id: 'google', label: 'Continue with Google', Logo: GoogleLogo },
]

/**
 * Third-party sign-in. The browser leaves for the backend, which runs the OpenID Connect authorization-code
 * flow and returns here with a session cookie, so no token ever reaches this app. A provider the server has
 * no credentials for stays disabled instead of leading to an error page.
 */
export function SocialButtons() {
  const { data: enabled = [], isPending } = useSocialProviders()

  return (
    <div>
      <div className="flex items-center gap-4 text-slate-200">
        <span className="h-px flex-1 bg-white/20" />
        <span className="text-sm">Or continue with</span>
        <span className="h-px flex-1 bg-white/20" />
      </div>
      <div className="mt-5 grid gap-3">
        {PROVIDERS.map(({ id, label, Logo }) => {
          const available = enabled.includes(id)
          return (
            <button
              key={id}
              type="button"
              disabled={isPending || !available}
              title={isPending || available ? undefined : 'Not available on this server'}
              onClick={() => startSocialLogin(id)}
              className={buttonClass}
            >
              <Logo /> {label}
            </button>
          )
        })}
      </div>
    </div>
  )
}
