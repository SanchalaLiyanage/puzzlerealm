import type { LucideIcon } from 'lucide-react'
import { useId, type ReactNode } from 'react'

interface SettingsSectionProps {
  id: string
  icon: LucideIcon
  title: string
  description: string
  children: ReactNode
}

/** A titled card; `id` doubles as the anchor target of the side navigation. */
export function SettingsSection({
  id,
  icon: Icon,
  title,
  description,
  children,
}: SettingsSectionProps) {
  return (
    <section
      id={id}
      aria-labelledby={`${id}-heading`}
      className="scroll-mt-24 rounded-3xl border border-white/10 glass p-5 sm:p-7"
    >
      <header className="flex items-start gap-4">
        <span className="grid size-11 shrink-0 place-items-center rounded-2xl bg-gold-400/10 text-gold-400 ring-1 ring-gold-400/30">
          <Icon className="size-5" aria-hidden="true" />
        </span>
        <div>
          <h2 id={`${id}-heading`} className="font-display text-xl font-extrabold text-white">
            {title}
          </h2>
          <p className="mt-1 text-sm text-slate-400">{description}</p>
        </div>
      </header>
      <div className="mt-6">{children}</div>
    </section>
  )
}

interface ToggleProps {
  label: string
  description: string
  checked: boolean
  onChange: (checked: boolean) => void
  disabled?: boolean
}

/** Accessible on/off switch (role="switch"), labelled and described for screen readers. */
export function Toggle({ label, description, checked, onChange, disabled }: ToggleProps) {
  const id = useId()
  return (
    <div className="flex items-center justify-between gap-6 py-4">
      <div className="min-w-0">
        <p id={`${id}-label`} className="font-semibold text-white">
          {label}
        </p>
        <p id={`${id}-desc`} className="mt-0.5 text-sm text-slate-400">
          {description}
        </p>
      </div>
      <button
        type="button"
        role="switch"
        aria-checked={checked}
        aria-labelledby={`${id}-label`}
        aria-describedby={`${id}-desc`}
        disabled={disabled}
        onClick={() => onChange(!checked)}
        className={`relative h-7 w-12 shrink-0 rounded-full border transition disabled:cursor-not-allowed disabled:opacity-50 ${checked ? 'border-gold-400 bg-gold-400' : 'border-white/25 bg-white/10'}`}
      >
        <span
          aria-hidden="true"
          className={`absolute left-0.5 top-0.5 size-5 rounded-full bg-white shadow transition-transform ${checked ? 'translate-x-5 bg-realm-950' : ''}`}
        />
      </button>
    </div>
  )
}

interface Option<T extends string> {
  value: T
  label: string
  hint?: string
}

interface SegmentedControlProps<T extends string> {
  legend: string
  description?: string
  value: T
  options: Option<T>[]
  onChange: (value: T) => void
}

/** Native radio inputs under the hood, so arrow-key navigation and form semantics work with no extra code. */
export function SegmentedControl<T extends string>({
  legend,
  description,
  value,
  options,
  onChange,
}: SegmentedControlProps<T>) {
  const name = useId()
  return (
    <fieldset className="py-4">
      <legend className="font-semibold text-white">{legend}</legend>
      {description && <p className="mt-0.5 text-sm text-slate-400">{description}</p>}
      <div
        className="mt-3 grid gap-2 rounded-2xl bg-realm-950/60 p-1"
        style={{ gridTemplateColumns: `repeat(${options.length}, minmax(0, 1fr))` }}
      >
        {options.map((option) => (
          <label key={option.value} className="relative cursor-pointer">
            <input
              type="radio"
              name={name}
              value={option.value}
              checked={option.value === value}
              onChange={() => onChange(option.value)}
              className="peer sr-only"
            />
            <span className="block rounded-xl px-3 py-2.5 text-center text-sm font-semibold text-slate-300 transition peer-checked:bg-gold-400 peer-checked:text-realm-950 peer-focus-visible:outline-2 peer-focus-visible:outline-offset-2 peer-focus-visible:outline-gold-400 hover:bg-white/5 peer-checked:hover:bg-gold-400">
              {option.label}
              {option.hint && (
                <span className="block text-xs font-normal opacity-75">{option.hint}</span>
              )}
            </span>
          </label>
        ))}
      </div>
    </fieldset>
  )
}

interface TextFieldProps {
  label: string
  value: string
  onChange: (value: string) => void
  error?: string | null
  hint?: string
  type?: 'text' | 'password'
  autoComplete?: string
  maxLength?: number
}

export function TextField({
  label,
  value,
  onChange,
  error,
  hint,
  type = 'text',
  autoComplete,
  maxLength,
}: TextFieldProps) {
  const id = useId()
  const describedBy =
    [error ? `${id}-error` : null, hint ? `${id}-hint` : null].filter(Boolean).join(' ') ||
    undefined
  return (
    <div>
      <label htmlFor={id} className="text-sm font-semibold text-white">
        {label}
      </label>
      <input
        id={id}
        type={type}
        value={value}
        maxLength={maxLength}
        autoComplete={autoComplete}
        aria-invalid={error ? true : undefined}
        aria-describedby={describedBy}
        onChange={(event) => onChange(event.target.value)}
        className={`mt-2 h-12 w-full rounded-xl border bg-white/[0.03] px-4 text-white placeholder:text-slate-500 transition focus:outline-none focus:ring-2 focus:ring-gold-400/25 ${error ? 'border-rose-400/70' : 'border-white/20 focus:border-gold-400'}`}
      />
      {hint && !error && (
        <p id={`${id}-hint`} className="mt-1.5 text-xs text-slate-400">
          {hint}
        </p>
      )}
      {error && (
        <p id={`${id}-error`} className="mt-1.5 text-sm text-rose-300">
          {error}
        </p>
      )}
    </div>
  )
}
