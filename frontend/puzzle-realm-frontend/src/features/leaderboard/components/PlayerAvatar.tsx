import { useState } from 'react'

const AVATAR_STYLES: Record<string, string> = {
  default: 'from-gold-300 to-gold-500 text-realm-950',
  coral: 'from-rose-300 to-orange-400 text-realm-950',
  ocean: 'from-sky-300 to-aqua-400 text-realm-950',
  star: 'from-violet-300 to-indigo-400 text-realm-950',
}

const SIZES = { sm: 'size-10 text-base', lg: 'size-20 text-3xl', xl: 'size-full text-5xl' } as const

interface PlayerAvatarProps {
  name: string
  avatarKey: string
  /** The player's uploaded picture, when they have one. A broken or missing image falls back to the built-in avatar. */
  imageUrl?: string
  size?: keyof typeof SIZES
}

/** Uploaded picture when available, otherwise the built-in avatar chosen by the public avatar key (the player's initial). */
export function PlayerAvatar({ name, avatarKey, imageUrl, size = 'sm' }: PlayerAvatarProps) {
  const [failedUrl, setFailedUrl] = useState<string>()
  const showImage = Boolean(imageUrl) && failedUrl !== imageUrl

  return (
    <span
      aria-hidden="true"
      className={`grid shrink-0 place-items-center overflow-hidden rounded-full bg-linear-to-b font-display font-bold ring-2 ring-white/20 ${AVATAR_STYLES[avatarKey] ?? AVATAR_STYLES.default} ${SIZES[size]}`}
    >
      {showImage ? (
        <img src={imageUrl} alt="" draggable={false} onError={() => setFailedUrl(imageUrl)} className="size-full object-cover" />
      ) : (
        name.charAt(0).toUpperCase()
      )}
    </span>
  )
}
