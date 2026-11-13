import { Minus, Move, Plus } from 'lucide-react'
import { useEffect, useRef, useState, type KeyboardEvent, type PointerEvent } from 'react'
import { isHttpError, toApiError } from '../../../api/httpClient'
import { ErrorMessage } from '../../../components/ui/ErrorMessage'
import { LoadingSpinner } from '../../../components/ui/LoadingSpinner'
import { buttonStyles } from '../../../components/ui/buttonStyles'
import { useUploadAvatar } from '../hooks/useAvatarMutations'
import {
  MAX_ZOOM,
  MIN_ZOOM,
  clampOffset,
  clampZoom,
  coverScale,
  type Offset,
} from '../logic/avatarCrop'
import { renderAvatar } from '../logic/avatarFile'

/** Side of the square crop area in CSS pixels. */
const VIEWPORT = 280
const KEY_STEP = 16

export interface AvatarSource {
  file: File
  /** Object URL owned by the caller, which revokes it when the dialog closes. */
  url: string
}

interface AvatarEditorDialogProps {
  source: AvatarSource
  onClose: () => void
}

/** Crop and zoom a chosen picture to a square, then upload it. Drag, arrow keys, the slider and +/- all work. */
export function AvatarEditorDialog({ source, onClose }: AvatarEditorDialogProps) {
  const upload = useUploadAvatar()
  const dialogRef = useRef<HTMLDivElement>(null)
  const imageRef = useRef<HTMLImageElement>(null)
  const cropRef = useRef<HTMLDivElement>(null)
  const drag = useRef<{ pointer: number; startX: number; startY: number; origin: Offset } | null>(
    null,
  )
  const [natural, setNatural] = useState<{ width: number; height: number } | null>(null)
  const [zoom, setZoom] = useState(MIN_ZOOM)
  const [rawOffset, setRawOffset] = useState<Offset>({ x: 0, y: 0 })
  const [localError, setLocalError] = useState<string | null>(null)
  const [preparing, setPreparing] = useState(false)

  const busy = preparing || upload.isPending
  // Clamped at render time so zooming out can never leave the image off-centre.
  const offset = natural
    ? clampOffset(rawOffset, natural.width, natural.height, VIEWPORT, zoom)
    : rawOffset
  const scale = natural ? coverScale(natural.width, natural.height, VIEWPORT) * zoom : 1

  useEffect(() => {
    cropRef.current?.focus()
    const onKey = (event: globalThis.KeyboardEvent) => {
      if (event.key === 'Escape' && !busy) onClose()
    }
    document.addEventListener('keydown', onKey)
    return () => document.removeEventListener('keydown', onKey)
  }, [busy, onClose])

  const move = (next: Offset) => {
    if (natural) setRawOffset(clampOffset(next, natural.width, natural.height, VIEWPORT, zoom))
  }

  const onPointerDown = (event: PointerEvent<HTMLDivElement>) => {
    if (!natural || busy) return
    event.currentTarget.setPointerCapture(event.pointerId)
    drag.current = {
      pointer: event.pointerId,
      startX: event.clientX,
      startY: event.clientY,
      origin: offset,
    }
  }
  const onPointerMove = (event: PointerEvent<HTMLDivElement>) => {
    const current = drag.current
    if (!current || current.pointer !== event.pointerId) return
    move({
      x: current.origin.x + event.clientX - current.startX,
      y: current.origin.y + event.clientY - current.startY,
    })
  }
  const endDrag = (event: PointerEvent<HTMLDivElement>) => {
    if (drag.current?.pointer === event.pointerId) drag.current = null
  }

  const onCropKeyDown = (event: KeyboardEvent<HTMLDivElement>) => {
    const steps: Record<string, Offset> = {
      ArrowLeft: { x: KEY_STEP, y: 0 },
      ArrowRight: { x: -KEY_STEP, y: 0 },
      ArrowUp: { x: 0, y: KEY_STEP },
      ArrowDown: { x: 0, y: -KEY_STEP },
    }
    const step = steps[event.key]
    if (step) {
      event.preventDefault()
      move({ x: offset.x + step.x, y: offset.y + step.y })
    } else if (event.key === '+' || event.key === '=') {
      setZoom((value) => clampZoom(value + 0.1))
    } else if (event.key === '-') {
      setZoom((value) => clampZoom(value - 0.1))
    }
  }

  // Keeps Tab inside the dialog while it is modal.
  const onDialogKeyDown = (event: KeyboardEvent<HTMLDivElement>) => {
    if (event.key !== 'Tab') return
    const focusable = dialogRef.current?.querySelectorAll<HTMLElement>(
      'button:not([disabled]), input:not([disabled]), [tabindex="0"]',
    )
    if (!focusable?.length) return
    const first = focusable[0]
    const last = focusable[focusable.length - 1]
    if (event.shiftKey && document.activeElement === first) {
      event.preventDefault()
      last.focus()
    } else if (!event.shiftKey && document.activeElement === last) {
      event.preventDefault()
      first.focus()
    }
  }

  const save = async () => {
    const image = imageRef.current
    if (!image || !natural) return
    setLocalError(null)
    setPreparing(true)
    try {
      const blob = await renderAvatar(image, offset, zoom, VIEWPORT)
      await upload.mutateAsync(blob)
      onClose()
    } catch (error) {
      setLocalError(
        isHttpError(error) || !(error instanceof Error) ? toApiError(error).message : error.message,
      )
    } finally {
      setPreparing(false)
    }
  }

  return (
    <div className="fixed inset-0 z-50 grid place-items-center overflow-y-auto bg-black/75 p-4 backdrop-blur-sm">
      <div
        ref={dialogRef}
        role="dialog"
        aria-modal="true"
        aria-labelledby="avatar-editor-title"
        onKeyDown={onDialogKeyDown}
        className="glass w-full max-w-md animate-fade-up rounded-3xl bg-realm-900/95 p-6 sm:p-7"
      >
        <h2 id="avatar-editor-title" className="font-display text-2xl font-extrabold text-white">
          Adjust your photo
        </h2>
        <p className="mt-1.5 text-sm text-slate-300">
          Drag to reposition and zoom to frame your face. The circle is what other players see.
        </p>

        <div className="mt-5 flex justify-center">
          <div
            ref={cropRef}
            tabIndex={0}
            role="group"
            aria-label="Crop area. Use the arrow keys to move the picture and plus or minus to zoom."
            onPointerDown={onPointerDown}
            onPointerMove={onPointerMove}
            onPointerUp={endDrag}
            onPointerCancel={endDrag}
            onKeyDown={onCropKeyDown}
            style={{ width: VIEWPORT, height: VIEWPORT, touchAction: 'none' }}
            className="relative cursor-grab touch-none select-none overflow-hidden rounded-2xl bg-realm-950 ring-1 ring-white/15 active:cursor-grabbing"
          >
            <img
              ref={imageRef}
              src={source.url}
              alt="Selected picture"
              draggable={false}
              onLoad={(event) =>
                setNatural({
                  width: event.currentTarget.naturalWidth,
                  height: event.currentTarget.naturalHeight,
                })
              }
              onError={() => setLocalError('That file could not be opened as an image.')}
              style={
                natural
                  ? {
                      position: 'absolute',
                      maxWidth: 'none',
                      width: natural.width * scale,
                      height: natural.height * scale,
                      left: VIEWPORT / 2 + offset.x - (natural.width * scale) / 2,
                      top: VIEWPORT / 2 + offset.y - (natural.height * scale) / 2,
                    }
                  : { opacity: 0, position: 'absolute' }
              }
            />
            {/* Circular window: the surrounding shadow dims everything that will be cropped away. */}
            <div
              aria-hidden="true"
              className="pointer-events-none absolute inset-3 rounded-full ring-2 ring-gold-400/90 shadow-[0_0_0_999px_rgba(3,15,27,0.68)]"
            />
            <div
              aria-hidden="true"
              className="pointer-events-none absolute inset-3 rounded-full opacity-30 [background:linear-gradient(rgba(255,255,255,.5),rgba(255,255,255,.5))_center/1px_100%_no-repeat,linear-gradient(rgba(255,255,255,.5),rgba(255,255,255,.5))_center/100%_1px_no-repeat]"
            />
            {!natural && !localError && (
              <span className="absolute inset-0 grid place-items-center">
                <LoadingSpinner />
              </span>
            )}
            <span
              aria-hidden="true"
              className="pointer-events-none absolute bottom-2 left-1/2 flex -translate-x-1/2 items-center gap-1.5 rounded-full bg-black/55 px-2.5 py-1 text-[11px] font-semibold text-slate-200"
            >
              <Move className="size-3" /> Drag
            </span>
          </div>
        </div>

        <div className="mt-5 flex items-center gap-3">
          <button
            type="button"
            aria-label="Zoom out"
            onClick={() => setZoom((value) => clampZoom(value - 0.25))}
            disabled={busy}
            className="grid size-9 place-items-center rounded-lg border border-white/15 text-slate-200 transition hover:bg-white/10 disabled:opacity-50"
          >
            <Minus className="size-4" aria-hidden="true" />
          </button>
          <input
            type="range"
            aria-label="Zoom"
            min={MIN_ZOOM}
            max={MAX_ZOOM}
            step={0.01}
            value={zoom}
            disabled={!natural || busy}
            onChange={(event) => setZoom(clampZoom(Number(event.target.value)))}
            className="h-2 flex-1 cursor-pointer accent-gold-400"
          />
          <button
            type="button"
            aria-label="Zoom in"
            onClick={() => setZoom((value) => clampZoom(value + 0.25))}
            disabled={busy}
            className="grid size-9 place-items-center rounded-lg border border-white/15 text-slate-200 transition hover:bg-white/10 disabled:opacity-50"
          >
            <Plus className="size-4" aria-hidden="true" />
          </button>
        </div>

        {localError && (
          <div className="mt-4">
            <ErrorMessage message={localError} />
          </div>
        )}

        <div className="mt-6 flex justify-end gap-3">
          <button type="button" onClick={onClose} disabled={busy} className={buttonStyles('ghost')}>
            Cancel
          </button>
          <button
            type="button"
            onClick={save}
            disabled={!natural || busy}
            className={buttonStyles('primary')}
          >
            {busy && <LoadingSpinner />} Save photo
          </button>
        </div>
      </div>
    </div>
  )
}
