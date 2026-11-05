import { Eye, EyeOff, type LucideIcon } from 'lucide-react'
import { useId, useState, type InputHTMLAttributes } from 'react'

interface AuthInputProps extends InputHTMLAttributes<HTMLInputElement> {
  label: string
  icon: LucideIcon
  error?: string
  /** Renders a show/hide toggle and treats the field as a password. */
  password?: boolean
}

/** Icon-led input whose label is visually replaced by the placeholder but stays available to screen readers. */
export function AuthInput({ label, icon: Icon, error, password = false, type = 'text', ...inputProps }: AuthInputProps) {
  const id = useId()
  const [visible, setVisible] = useState(false)

  return (
    <div>
      <label htmlFor={id} className="sr-only">{label}</label>
      <div
        className={`flex h-[3.4rem] items-center gap-3 rounded-2xl border bg-white/[0.03] px-4 transition focus-within:border-gold-400 focus-within:ring-2 focus-within:ring-gold-400/25 ${
          error ? 'border-rose-400/70' : 'border-white/25'
        }`}
      >
        <Icon className="size-5 shrink-0 text-slate-300" aria-hidden="true" />
        <input
          id={id}
          type={password ? (visible ? 'text' : 'password') : type}
          placeholder={label}
          aria-invalid={error ? true : undefined}
          aria-describedby={error ? `${id}-error` : undefined}
          className="h-full min-w-0 flex-1 bg-transparent text-white placeholder:text-slate-300/80 focus:outline-none"
          {...inputProps}
        />
        {password && (
          <button
            type="button"
            onClick={() => setVisible((v) => !v)}
            aria-label={visible ? 'Hide password' : 'Show password'}
            aria-pressed={visible}
            className="rounded-md p-1 text-slate-300 transition hover:text-white"
          >
            {visible ? <Eye className="size-5" aria-hidden="true" /> : <EyeOff className="size-5" aria-hidden="true" />}
          </button>
        )}
      </div>
      {error && <p id={`${id}-error`} className="mt-1.5 pl-1 text-sm text-rose-300">{error}</p>}
    </div>
  )
}
