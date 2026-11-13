import type { SocialProvider } from '../types'

/**
 * Starts third-party sign-in with a full-page navigation: the backend owns the OAuth state, nonce and PKCE
 * verifier in the session, then redirects back to the app once it has set the session cookie.
 */
export function startSocialLogin(
  provider: SocialProvider,
  baseUrl: string | undefined = import.meta.env.VITE_API_BASE_URL,
) {
  window.location.assign(`${(baseUrl ?? '').replace(/\/$/, '')}/oauth2/authorization/${provider}`)
}

const MESSAGES: Record<string, string> = {
  cancelled: 'Sign-in was cancelled. You can try again whenever you are ready.',
  email_in_use: 'An account with this email already exists. Sign in with your password instead.',
  email_unavailable:
    'The provider did not share an email address, so we could not create your account.',
  email_unverified:
    'Your email address is not verified with that provider. Verify it and try again.',
  account_disabled: 'This account is unavailable.',
  failed: 'Sign-in with that provider failed. Please try again.',
}

/** Maps the backend's fixed `social_error` code to a message; unknown codes never echo into the page. */
export function socialErrorMessage(code: string | null): string | null {
  if (!code) return null
  return MESSAGES[code] ?? MESSAGES.failed
}
