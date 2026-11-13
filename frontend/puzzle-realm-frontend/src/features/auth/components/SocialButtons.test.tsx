import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { renderRoute } from '../../../test/renderWithProviders'
import { authApi } from '../api/authApi'
import * as socialLogin from '../utils/socialLogin'
import { SocialButtons } from './SocialButtons'

vi.mock('../api/authApi')

beforeEach(() => {
  vi.resetAllMocks()
})

describe('SocialButtons', () => {
  it('enables only the providers the server reports and starts the flow on click', async () => {
    vi.mocked(authApi.providers).mockResolvedValue(['google'])
    const start = vi.spyOn(socialLogin, 'startSocialLogin').mockImplementation(() => {})
    renderRoute(<SocialButtons />)

    const google = screen.getByRole('button', { name: /continue with google/i })
    await waitFor(() => expect(google).toBeEnabled())
    expect(screen.getAllByRole('button')).toHaveLength(1)

    await userEvent.click(google)
    expect(start).toHaveBeenCalledWith('google')
  })

  it('keeps everything disabled while the provider list is loading or empty', async () => {
    vi.mocked(authApi.providers).mockResolvedValue([])
    renderRoute(<SocialButtons />)
    await waitFor(() => expect(authApi.providers).toHaveBeenCalled())
    expect(screen.getByRole('button', { name: /continue with google/i })).toBeDisabled()
    expect(screen.getAllByRole('button')).toHaveLength(1)
  })
})

describe('socialErrorMessage', () => {
  it('maps known codes, falls back for unknown ones and ignores a missing code', () => {
    expect(socialLogin.socialErrorMessage(null)).toBeNull()
    expect(socialLogin.socialErrorMessage('email_in_use')).toMatch(/already exists/i)
    expect(socialLogin.socialErrorMessage('<script>')).toBe(
      socialLogin.socialErrorMessage('failed'),
    )
  })
})
