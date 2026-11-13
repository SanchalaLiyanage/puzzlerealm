import { Check, Eye, EyeOff, type LucideIcon } from 'lucide-react'
import { useId, useState, type InputHTMLAttributes } from 'react'

interface AuthInputProps extends InputHTMLAttributes<HTMLInputElement> {
  label: string
  icon: LucideIcon
  error?: string
  hint?: string
  /** Renders a show/hide toggle and treats the field as a password. */
  password?: boolean
}

/** Icon-led input whose label is visually replaced by the placeholder but stays available to screen readers. */
export function AuthInput({
  label,
  icon: Icon,
  error,
  hint,
  password = false,
  type = 'text',
  value,
  ...inputProps
}: AuthInputProps) {
  const id = useId()
  const [visible, setVisible] = useState(false)
  const hasValue = typeof value === 'string' && value.length > 0

  return (
    <div className="group">
      <div
        className={`relative flex h-[4.35rem] items-center gap-3 rounded-2xl border bg-slate-950/35 px-4 pt-3 transition duration-200 hover:border-white/35 focus-within:-translate-y-0.5 focus-within:border-sky-300 focus-within:bg-sky-300/[0.07] focus-within:shadow-[0_10px_30px_rgba(14,165,233,0.12)] focus-within:ring-4 focus-within:ring-sky-300/10 ${
          error
            ? 'border-rose-400/70 focus-within:border-rose-300 focus-within:ring-rose-400/10'
            : hasValue
              ? 'border-emerald-300/45'
              : 'border-white/20'
        }`}
      >
        <Icon
          className={`size-5 shrink-0 transition ${error ? 'text-rose-300' : hasValue ? 'text-emerald-300' : 'text-sky-200/80 group-focus-within:text-sky-200'}`}
          aria-hidden="true"
        />
        <label
          htmlFor={id}
          className={`pointer-events-none absolute left-[3.25rem] top-2 text-[0.68rem] font-semibold uppercase tracking-[0.13em] transition ${error ? 'text-rose-200' : 'text-slate-400 group-focus-within:text-sky-200'}`}
        >
          {label}
        </label>
        <input
          id={id}
          type={password ? (visible ? 'text' : 'password') : type}
          aria-invalid={error ? true : undefined}
          aria-describedby={error ? `${id}-error` : undefined}
          className="h-full min-w-0 flex-1 self-end bg-transparent pb-2 text-[0.97rem] text-white placeholder:text-slate-500 focus:outline-none focus-visible:outline-none"
          value={value}
          {...inputProps}
        />
        {password && (
          <button
            type="button"
            onClick={() => setVisible((v) => !v)}
            aria-label={visible ? 'Hide password' : 'Show password'}
            aria-pressed={visible}
            className="mb-1 rounded-xl p-2 text-slate-300 transition hover:bg-white/10 hover:text-white focus:outline-none focus-visible:ring-2 focus-visible:ring-sky-300"
          >
            {visible ? (
              <Eye className="size-5" aria-hidden="true" />
            ) : (
              <EyeOff className="size-5" aria-hidden="true" />
            )}
          </button>
        )}
        {!password && hasValue && !error && (
          <Check className="mb-1 size-4 shrink-0 text-emerald-300" aria-label="Field complete" />
        )}
      </div>
      {error ? (
        <p id={`${id}-error`} className="mt-1.5 pl-1 text-sm text-rose-300">
          {error}
        </p>
      ) : hint ? (
        <p className="mt-1.5 pl-1 text-xs text-slate-400">{hint}</p>
      ) : null}
    </div>
  )
}
