import { clampOffset, sourceRect, type Offset } from './avatarCrop'

/** Client-side checks give instant feedback; the server repeats every rule and stays the authority. */
export const ACCEPTED_TYPES = ['image/jpeg', 'image/png', 'image/webp'] as const
/** Sources are resized before upload, so this limit is generous; the upload itself is a few hundred KB. */
export const MAX_SOURCE_BYTES = 15 * 1024 * 1024
export const OUTPUT_SIZE = 512

export function validateAvatarFile(file: Pick<File, 'type' | 'size'>): string | null {
  if (!(ACCEPTED_TYPES as readonly string[]).includes(file.type))
    return 'Choose a JPEG, PNG or WebP image.'
  if (file.size > MAX_SOURCE_BYTES) return 'That image is too large. Choose one under 15 MB.'
  return null
}

function canvasBlob(
  canvas: HTMLCanvasElement,
  type: string,
  quality: number,
): Promise<Blob | null> {
  return new Promise((resolve) => canvas.toBlob(resolve, type, quality))
}

/**
 * Renders the visible square at OUTPUT_SIZE. Re-encoding also strips EXIF/GPS metadata and keeps the upload small.
 * WebP is preferred; browsers that cannot encode it silently return PNG, so that case falls back to JPEG.
 */
export async function renderAvatar(
  image: HTMLImageElement,
  offset: Offset,
  zoom: number,
  viewport: number,
): Promise<Blob> {
  const width = image.naturalWidth
  const height = image.naturalHeight
  const rect = sourceRect(
    clampOffset(offset, width, height, viewport, zoom),
    width,
    height,
    viewport,
    zoom,
  )
  const canvas = document.createElement('canvas')
  canvas.width = OUTPUT_SIZE
  canvas.height = OUTPUT_SIZE
  const context = canvas.getContext('2d')
  if (!context) throw new Error('Image editing is not supported in this browser.')
  context.imageSmoothingQuality = 'high'
  context.fillStyle = '#06121f'
  context.fillRect(0, 0, OUTPUT_SIZE, OUTPUT_SIZE)
  context.drawImage(image, rect.sx, rect.sy, rect.size, rect.size, 0, 0, OUTPUT_SIZE, OUTPUT_SIZE)

  const webp = await canvasBlob(canvas, 'image/webp', 0.9)
  if (webp?.type === 'image/webp') return webp
  const jpeg = await canvasBlob(canvas, 'image/jpeg', 0.9)
  if (!jpeg) throw new Error('The image could not be prepared. Try a different file.')
  return jpeg
}
