import { useState } from 'react'
import { parseEmoji, SUGGESTED_EMOJIS } from '@/domain/booking/bookingEmoji'
import { Input } from '@/adapters/in/ui/kit'

/**
 * Selector de emoji opcional: rejilla de emojis habituales (botones de 44 px, aptos para ratón, teclado y tacto), la
 * opción de quitarlo y un campo para escribir o pegar cualquier otro (se admiten los compuestos). Solo presentación.
 */
export default function EmojiPicker({
  value,
  onChange,
  label = 'Emoji de la reserva (opcional)',
}: {
  value: string | null
  onChange: (emoji: string | null) => void
  label?: string
}) {
  const [custom, setCustom] = useState('')
  const [invalid, setInvalid] = useState(false)

  function typeCustom(text: string) {
    setCustom(text)
    const parsed = parseEmoji(text)
    setInvalid(parsed === null)
    if (parsed !== null) onChange(parsed ?? null)
  }

  return (
    <fieldset className="grid gap-1.5">
      <legend className="text-sm font-semibold text-slate-700">{label}</legend>
      <div role="radiogroup" aria-label={label} className="flex flex-wrap gap-2">
        <button
          type="button"
          role="radio"
          aria-checked={value === null}
          onClick={() => {
            setCustom('')
            setInvalid(false)
            onChange(null)
          }}
          className={`grid min-h-11 place-items-center rounded-xl border px-3 text-sm font-medium focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-brand-600 ${
            value === null ? 'border-brand-600 bg-brand-50 text-brand-900 ring-2 ring-brand-600/30' : 'border-slate-300 bg-white text-slate-700 hover:bg-slate-50'
          }`}
        >
          Sin emoji
        </button>
        {SUGGESTED_EMOJIS.map((emoji) => (
          <button
            key={emoji}
            type="button"
            role="radio"
            aria-checked={value === emoji}
            aria-label={`Emoji ${emoji}`}
            onClick={() => {
              setCustom('')
              setInvalid(false)
              onChange(emoji)
            }}
            className={`grid size-11 place-items-center rounded-xl border text-2xl leading-none focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-brand-600 ${
              value === emoji ? 'border-brand-600 bg-brand-50 ring-2 ring-brand-600/30' : 'border-slate-300 bg-white hover:bg-slate-50'
            }`}
          >
            <span aria-hidden="true">{emoji}</span>
          </button>
        ))}
      </div>
      <label className="grid max-w-xs gap-1 text-sm font-medium text-slate-600">
        O escribe o pega otro
        <Input
          value={custom}
          onChange={(e) => typeCustom(e.target.value)}
          aria-invalid={invalid || undefined}
          aria-describedby={invalid ? 'emoji-error' : undefined}
          autoComplete="off"
          inputMode="text"
          maxLength={32}
        />
      </label>
      {invalid && (
        <p id="emoji-error" role="alert" className="text-sm text-red-700">
          Escribe un único emoji.
        </p>
      )}
    </fieldset>
  )
}
