import { useEffect, useRef } from 'react'
import { ErrorMessage } from '../../../components/ui/ErrorMessage'
import { LoadingSpinner } from '../../../components/ui/LoadingSpinner'
import { buttonStyles } from '../../../components/ui/buttonStyles'
import { formatPoints } from '../format'
import type { CatalogItem } from '../types'

interface ConfirmRedeemDialogProps {
  item: CatalogItem
  balance: number
  pending: boolean
  error: string | null
  onConfirm: () => void
  onCancel: () => void
}

/** Spending points cannot be undone, so every redemption is confirmed. Escape cancels; focus starts on the safe action. */
export function ConfirmRedeemDialog({
  item,
  balance,
  pending,
  error,
  onConfirm,
  onCancel,
}: ConfirmRedeemDialogProps) {
  const cancelRef = useRef<HTMLButtonElement>(null)

  useEffect(() => {
    cancelRef.current?.focus()
    const onKey = (event: KeyboardEvent) => {
      if (event.key === 'Escape' && !pending) onCancel()
    }
    document.addEventListener('keydown', onKey)
    return () => document.removeEventListener('keydown', onKey)
  }, [onCancel, pending])

  return (
    <div className="fixed inset-0 z-50 grid place-items-center bg-black/70 p-4 backdrop-blur-sm">
      <div
        role="dialog"
        aria-modal="true"
        aria-labelledby="redeem-title"
        className="glass w-full max-w-md rounded-2xl bg-realm-900/95 p-6"
      >
        <h2 id="redeem-title" className="font-display text-2xl font-extrabold text-white">
          Redeem {item.name}?
        </h2>
        <p className="mt-3 text-slate-300">{item.description}</p>
        <dl className="mt-5 space-y-2 rounded-xl border border-white/10 bg-black/20 p-4 text-sm">
          <div className="flex justify-between">
            <dt className="text-slate-300">Cost</dt>
            <dd className="font-semibold text-white">{formatPoints(item.cost)} points</dd>
          </div>
          <div className="flex justify-between">
            <dt className="text-slate-300">Balance after</dt>
            <dd className="font-semibold text-gold-300">
              {formatPoints(balance - item.cost)} points
            </dd>
          </div>
        </dl>
        {error && (
          <div className="mt-4">
            <ErrorMessage message={error} />
          </div>
        )}
        <div className="mt-6 flex justify-end gap-3">
          <button
            ref={cancelRef}
            type="button"
            onClick={onCancel}
            disabled={pending}
            className={buttonStyles('ghost')}
          >
            Cancel
          </button>
          <button
            type="button"
            onClick={onConfirm}
            disabled={pending}
            className={buttonStyles('primary')}
          >
            {pending && <LoadingSpinner />} Confirm redeem
          </button>
        </div>
      </div>
    </div>
  )
}
