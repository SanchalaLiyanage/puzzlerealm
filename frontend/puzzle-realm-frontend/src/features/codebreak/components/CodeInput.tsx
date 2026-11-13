import { useRef, type ClipboardEvent, type KeyboardEvent } from 'react'

interface CodeInputProps {
  digits: string[]
  onChange: (digits: string[]) => void
  onSubmit: () => void
  disabled?: boolean
  invalid?: boolean
}

/** One box per digit with auto-advance, backspace navigation and paste support. */
export function CodeInput({
  digits,
  onChange,
  onSubmit,
  disabled = false,
  invalid = false,
}: CodeInputProps) {
  const inputs = useRef<(HTMLInputElement | null)[]>([])
  const focus = (index: number) =>
    inputs.current[Math.min(Math.max(index, 0), digits.length - 1)]?.focus()

  const setDigit = (index: number, value: string) => {
    const next = [...digits]
    next[index] = value
    onChange(next)
  }

  const handleChange = (index: number, raw: string) => {
    const digit = raw.replace(/\D/g, '').slice(-1)
    setDigit(index, digit)
    if (digit) focus(index + 1)
  }

  const handleKeyDown = (index: number, event: KeyboardEvent<HTMLInputElement>) => {
    if (event.key === 'Backspace' && !digits[index]) {
      event.preventDefault()
      setDigit(Math.max(index - 1, 0), '')
      focus(index - 1)
    } else if (event.key === 'ArrowLeft') {
      focus(index - 1)
    } else if (event.key === 'ArrowRight') {
      focus(index + 1)
    } else if (event.key === 'Enter') {
      event.preventDefault()
      onSubmit()
    }
  }

  const handlePaste = (event: ClipboardEvent<HTMLInputElement>) => {
    const pasted = event.clipboardData.getData('text').replace(/\D/g, '').slice(0, digits.length)
    if (!pasted) return
    event.preventDefault()
    onChange(digits.map((_, i) => pasted[i] ?? ''))
    focus(pasted.length)
  }

  return (
    <div role="group" aria-label="Your guess" className="flex justify-center gap-2.5 sm:gap-3">
      {digits.map((digit, index) => (
        <input
          key={index}
          ref={(el) => {
            inputs.current[index] = el
          }}
          value={digit}
          disabled={disabled}
          inputMode="numeric"
          autoComplete="off"
          maxLength={2}
          aria-label={`Digit ${index + 1} of ${digits.length}`}
          aria-invalid={invalid || undefined}
          onChange={(e) => handleChange(index, e.target.value)}
          onKeyDown={(e) => handleKeyDown(index, e)}
          onPaste={handlePaste}
          onFocus={(e) => e.target.select()}
          className={`size-14 rounded-2xl border bg-realm-950/70 text-center font-display text-3xl font-bold text-white caret-gold-400 transition focus:border-gold-400 focus:outline-none focus:ring-2 focus:ring-gold-400/30 disabled:opacity-50 sm:size-16 ${
            invalid ? 'border-rose-400/70' : digit ? 'border-sky-400/60' : 'border-white/20'
          }`}
        />
      ))}
    </div>
  )
}
