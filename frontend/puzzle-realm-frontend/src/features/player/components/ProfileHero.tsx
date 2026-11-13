import { Camera, Settings, Sparkles, Trash2 } from 'lucide-react'
import { useRef, useState, type ChangeEvent, type DragEvent } from 'react'
import { Link } from 'react-router-dom'
import { toApiError } from '../../../api/httpClient'
import bannerArt from '../../../assets/landing/dash-header.jpg'
import { ErrorMessage } from '../../../components/ui/ErrorMessage'
import { LoadingSpinner } from '../../../components/ui/LoadingSpinner'
import { buttonStyles } from '../../../components/ui/buttonStyles'
import { PlayerAvatar } from '../../leaderboard/components/PlayerAvatar'
import type { PlayerIdentity } from '../api/playerApi'
import { useRemoveAvatar } from '../hooks/useAvatarMutations'
import { ACCEPTED_TYPES, validateAvatarFile } from '../logic/avatarFile'
import { levelProgress } from '../logic/level'
import { AvatarEditorDialog, type AvatarSource } from './AvatarEditorDialog'

const RING = 88
const CIRCUMFERENCE = 2 * Math.PI * RING

interface ProfileHeroProps {
  profile: PlayerIdentity
}

/** Banner, level-progress ring around the avatar, and the photo controls (choose, drag and drop, remove). */
export function ProfileHero({ profile }: ProfileHeroProps) {
  const progress = levelProgress(profile.experiencePoints)
  const inputRef = useRef<HTMLInputElement>(null)
  const remove = useRemoveAvatar()
  const [source, setSource] = useState<AvatarSource | null>(null)
  const [fileError, setFileError] = useState<string | null>(null)
  const [dragging, setDragging] = useState(false)

  const openFile = (file: File | undefined) => {
    if (!file) return
    const problem = validateAvatarFile(file)
    setFileError(problem)
    if (!problem) setSource({ file, url: URL.createObjectURL(file) })
  }

  const closeEditor = () => {
    if (source) URL.revokeObjectURL(source.url)
    setSource(null)
  }

  const onChoose = (event: ChangeEvent<HTMLInputElement>) => {
    openFile(event.target.files?.[0])
    event.target.value = '' // choosing the same file again must still fire a change
  }

  const onDrop = (event: DragEvent<HTMLElement>) => {
    event.preventDefault()
    setDragging(false)
    openFile(event.dataTransfer.files[0])
  }

  const removeError = remove.error ? toApiError(remove.error).message : null

  return (
    <section aria-labelledby="profile-name" className="glass relative overflow-hidden rounded-3xl">
      <div className="relative h-36 sm:h-44">
        <img
          src={bannerArt}
          alt=""
          aria-hidden="true"
          className="absolute inset-0 size-full object-cover opacity-70"
        />
        <div
          aria-hidden="true"
          className="absolute inset-0 bg-linear-to-b from-realm-950/20 via-realm-900/40 to-realm-900"
        />
        <div
          aria-hidden="true"
          className="absolute -left-10 top-4 size-56 animate-glow rounded-full bg-aqua-400/25 blur-3xl"
        />
        <div
          aria-hidden="true"
          className="absolute right-8 top-0 size-64 animate-glow rounded-full bg-gold-400/20 blur-3xl [animation-delay:1.5s]"
        />
      </div>

      <div className="relative px-5 pb-7 sm:px-8">
        <div className="-mt-20 flex flex-col items-center gap-6 sm:-mt-24 sm:flex-row sm:items-end">
          <div
            onDragOver={(event) => {
              event.preventDefault()
              setDragging(true)
            }}
            onDragLeave={() => setDragging(false)}
            onDrop={onDrop}
            className="relative size-44 shrink-0 sm:size-48"
          >
            <svg viewBox="0 0 192 192" className="absolute inset-0 -rotate-90" aria-hidden="true">
              <circle
                cx="96"
                cy="96"
                r={RING}
                fill="none"
                strokeWidth="6"
                className="stroke-white/10"
              />
              <circle
                cx="96"
                cy="96"
                r={RING}
                fill="none"
                strokeWidth="6"
                strokeLinecap="round"
                strokeDasharray={CIRCUMFERENCE}
                strokeDashoffset={CIRCUMFERENCE * (1 - progress.fraction)}
                className="stroke-gold-400 transition-[stroke-dashoffset] duration-1000 ease-out drop-shadow-[0_0_8px_rgba(245,185,66,0.7)]"
              />
            </svg>
            <div
              className={`absolute inset-3.5 rounded-full transition ${dragging ? 'scale-105 ring-4 ring-aqua-400' : ''}`}
            >
              <PlayerAvatar
                name={profile.displayName}
                avatarKey={profile.avatarKey}
                imageUrl={profile.avatarUrl}
                size="xl"
              />
              {dragging && (
                <span className="absolute inset-0 grid place-items-center rounded-full bg-realm-950/75 px-3 text-center text-xs font-semibold text-aqua-400">
                  Drop to set photo
                </span>
              )}
            </div>
            <button
              type="button"
              aria-label="Change profile photo"
              onClick={() => inputRef.current?.click()}
              disabled={remove.isPending}
              className="absolute bottom-3 right-3 grid size-10 place-items-center rounded-full bg-linear-to-b from-gold-300 to-gold-500 text-realm-950 shadow-lg ring-4 ring-realm-900 transition hover:scale-110 disabled:opacity-60"
            >
              <Camera className="size-5" aria-hidden="true" />
            </button>
            <span className="absolute -bottom-2 left-1/2 -translate-x-1/2 whitespace-nowrap rounded-full border border-gold-400/50 bg-realm-900 px-3 py-1 font-display text-xs font-bold uppercase tracking-wider text-gold-300">
              Level {profile.level}
            </span>
          </div>

          <div className="min-w-0 flex-1 text-center sm:pb-3 sm:text-left">
            <p className="flex items-center justify-center gap-2 text-xs font-semibold uppercase tracking-[0.3em] text-gold-400 sm:justify-start">
              <Sparkles className="size-3.5" aria-hidden="true" /> Player profile
            </p>
            <h1
              id="profile-name"
              className="mt-2 truncate font-display text-3xl font-extrabold tracking-tight text-white sm:text-4xl"
            >
              {profile.displayName}
            </h1>
            <p className="mt-1 text-slate-400">@{profile.username}</p>
          </div>

          <div className="flex flex-wrap justify-center gap-3 sm:pb-3">
            <button
              type="button"
              onClick={() => inputRef.current?.click()}
              disabled={remove.isPending}
              className={buttonStyles('primary')}
            >
              <Camera className="size-4" aria-hidden="true" />{' '}
              {profile.avatarUrl ? 'Change photo' : 'Upload photo'}
            </button>
            {profile.avatarUrl && (
              <button
                type="button"
                onClick={() => remove.mutate()}
                disabled={remove.isPending}
                className={buttonStyles('ghost', 'md', 'border border-white/15')}
              >
                {remove.isPending ? (
                  <LoadingSpinner />
                ) : (
                  <Trash2 className="size-4" aria-hidden="true" />
                )}{' '}
                Remove
              </button>
            )}
            <Link
              to="/settings#profile"
              className={buttonStyles('ghost', 'md', 'border border-white/15')}
            >
              <Settings className="size-4" aria-hidden="true" /> Edit profile
            </Link>
          </div>
        </div>

        <div className="mt-8" role="group" aria-label="Level progress">
          <div className="mb-2 flex items-baseline justify-between text-sm">
            <span className="font-semibold text-white">
              {profile.experiencePoints.toLocaleString()} XP
            </span>
            <span className="text-slate-400">
              {progress.remaining.toLocaleString()} XP to level {profile.level + 1}
            </span>
          </div>
          <div
            role="progressbar"
            aria-valuemin={0}
            aria-valuemax={progress.span}
            aria-valuenow={progress.into}
            aria-label={`Level ${profile.level} progress`}
            className="h-2.5 overflow-hidden rounded-full bg-white/10"
          >
            <div
              className="h-full rounded-full bg-linear-to-r from-aqua-400 to-gold-400 transition-[width] duration-1000 ease-out"
              style={{ width: `${progress.fraction * 100}%` }}
            />
          </div>
        </div>

        <input
          ref={inputRef}
          type="file"
          accept={ACCEPTED_TYPES.join(',')}
          onChange={onChoose}
          className="sr-only"
          tabIndex={-1}
          aria-hidden="true"
          data-testid="avatar-file-input"
        />
        <p className="mt-4 text-xs text-slate-500">
          JPEG, PNG or WebP. You can also drop a picture onto your avatar. Photos are cropped to a
          square and stored securely with your profile.
        </p>
        {(fileError ?? removeError) && (
          <div className="mt-3">
            <ErrorMessage message={(fileError ?? removeError) as string} />
          </div>
        )}
      </div>

      {source && <AvatarEditorDialog source={source} onClose={closeEditor} />}
    </section>
  )
}
