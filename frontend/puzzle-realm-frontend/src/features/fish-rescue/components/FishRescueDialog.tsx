import { useEffect, useRef } from 'react'
import { FishRescuePanel } from './FishRescuePanel'

type FishRescueDialogProps = Parameters<typeof FishRescuePanel>[0]

/**
 * Presents the (server-driven) Fish Rescue panel as a modal dialog. The game is waiting on the rescue, so it
 * cannot be dismissed with Escape; the panel itself offers "Give up". Focus moves into the dialog on open and
 * the page behind it is hidden from assistive technology and from scrolling.
 */
export function FishRescueDialog(props: FishRescueDialogProps) {
  const dialog = useRef<HTMLDivElement>(null)

  useEffect(() => {
    const previous = document.activeElement as HTMLElement | null
    const overflow = document.body.style.overflow
    document.body.style.overflow = 'hidden'
    dialog.current?.focus()
    return () => {
      document.body.style.overflow = overflow
      previous?.focus?.()
    }
  }, [])

  return (
    <div className="fixed inset-0 z-50 grid place-items-center overflow-y-auto bg-realm-950/80 p-4 backdrop-blur-sm">
      <div
        ref={dialog}
        role="dialog"
        aria-modal="true"
        aria-label="Fish Rescue second chance"
        tabIndex={-1}
        onKeyDown={(event) => {
          if (event.key === 'Tab') trapFocus(event, dialog.current)
        }}
        className="w-full max-w-2xl outline-none"
      >
        <FishRescuePanel {...props} />
      </div>
    </div>
  )
}

function trapFocus(event: React.KeyboardEvent, root: HTMLElement | null) {
  const focusable = root?.querySelectorAll<HTMLElement>(
    'a[href], button:not([disabled]), input:not([disabled])',
  )
  if (!focusable || focusable.length === 0) return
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
