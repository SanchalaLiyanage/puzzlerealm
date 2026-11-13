/**
 * Resolves where to go after authenticating. Only same-origin absolute paths are honoured,
 * which prevents open-redirect abuse through a crafted `from` value.
 */
export function resolvePostAuthPath(state: unknown): string {
  const from =
    typeof state === 'object' && state !== null && 'from' in state
      ? (state as { from: unknown }).from
      : undefined
  if (
    typeof from === 'string' &&
    from.startsWith('/') &&
    !from.startsWith('//') &&
    !/^\/(login|signup)(\/|\?|$)/.test(from)
  ) {
    return from
  }
  return '/dashboard'
}
