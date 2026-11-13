/** Pure geometry for the avatar cropper: a square viewport over an image that can be zoomed and dragged. */

export interface Offset {
  x: number
  y: number
}
export interface SourceRect {
  sx: number
  sy: number
  size: number
}

export const MIN_ZOOM = 1
export const MAX_ZOOM = 4

/** Scale at which the image exactly covers the square viewport (no empty edges at zoom 1). */
export function coverScale(width: number, height: number, viewport: number): number {
  return viewport / Math.min(width, height)
}

export const clampZoom = (zoom: number) => Math.min(MAX_ZOOM, Math.max(MIN_ZOOM, zoom))

/** `offset` is how far the image centre sits from the viewport centre. It is limited so the image always covers the viewport. */
export function clampOffset(
  offset: Offset,
  width: number,
  height: number,
  viewport: number,
  zoom: number,
): Offset {
  const scale = coverScale(width, height, viewport) * clampZoom(zoom)
  const maxX = Math.max(0, (width * scale - viewport) / 2)
  const maxY = Math.max(0, (height * scale - viewport) / 2)
  // "+ 0" turns a negative zero (from clamping against -0) into a plain 0.
  return {
    x: Math.min(maxX, Math.max(-maxX, offset.x)) + 0,
    y: Math.min(maxY, Math.max(-maxY, offset.y)) + 0,
  }
}

/** The square region of the original image that is visible in the viewport. */
export function sourceRect(
  offset: Offset,
  width: number,
  height: number,
  viewport: number,
  zoom: number,
): SourceRect {
  const scale = coverScale(width, height, viewport) * clampZoom(zoom)
  const o = clampOffset(offset, width, height, viewport, zoom)
  return {
    sx: ((width * scale) / 2 - viewport / 2 - o.x) / scale,
    sy: ((height * scale) / 2 - viewport / 2 - o.y) / scale,
    size: viewport / scale,
  }
}
