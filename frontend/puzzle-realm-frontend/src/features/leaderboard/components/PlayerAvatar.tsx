const AVATAR_STYLES: Record<string, string> = {
  default: 'from-gold-300 to-gold-500 text-realm-950',
  coral: 'from-rose-300 to-orange-400 text-realm-950',
  ocean: 'from-sky-300 to-aqua-400 text-realm-950',
  star: 'from-violet-300 to-indigo-400 text-realm-950',
}

const SIZES = { sm: 'size-10 text-base', lg: 'size-20 text-3xl' } as const

/** Avatar chosen by the player's public avatar key; shows their initial, so no image assets or private data are needed. */
export function PlayerAvatar({ name, avatarKey, size = 'sm' }: { name: string; avatarKey: string; size?: keyof typeof SIZES }) {
  return (
    <span
      aria-hidden="true"
      className={`grid shrink-0 place-items-center rounded-full bg-linear-to-b font-display font-bold ring-2 ring-white/20 ${AVATAR_STYLES[avatarKey] ?? AVATAR_STYLES.default} ${SIZES[size]}`}
    >
      {name.charAt(0).toUpperCase()}
    </span>
  )
}
