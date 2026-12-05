import { Check, Circle } from 'lucide-react'
import { passwordChecklist, PASSWORD_LIMITS, type PasswordIssue, type PasswordRequirement } from '@/domain/user/passwordPolicy'

const REQUIREMENTS: ReadonlyArray<{ id: PasswordRequirement; text: string }> = [
  { id: 'length', text: `Al menos ${PASSWORD_LIMITS.min} caracteres` },
  { id: 'uppercase', text: 'Una mayúscula' },
  { id: 'lowercase', text: 'Una minúscula' },
  { id: 'digit', text: 'Un número' },
  { id: 'special', text: 'Un carácter especial (por ejemplo ! - _ . ,)' },
]

const ISSUE_TEXT: Record<PasswordIssue, string> = {
  TOO_SHORT: `La contraseña debe tener al menos ${PASSWORD_LIMITS.min} caracteres.`,
  TOO_LONG: `La contraseña es demasiado larga (máximo ${PASSWORD_LIMITS.maxBytes} bytes; las tildes y símbolos ocupan más de uno).`,
  NO_UPPERCASE: 'La contraseña debe incluir una mayúscula.',
  NO_LOWERCASE: 'La contraseña debe incluir una minúscula.',
  NO_DIGIT: 'La contraseña debe incluir un número.',
  NO_SPECIAL: 'La contraseña debe incluir un carácter especial.',
  TOO_COMMON: 'Esa contraseña es demasiado común. Elige otra.',
  CONTAINS_PERSONAL_DATA: 'La contraseña no puede contener tu correo ni tu nombre.',
}

/** Texto en español del primer incumplimiento de la política. */
export const passwordIssueText = (issues: readonly PasswordIssue[]): string => ISSUE_TEXT[issues[0]]

/** Lista de requisitos de la contraseña con lo que ya se cumple (el estado se dice con texto, no solo con color). */
export default function PasswordRequirements({ id, password }: { id: string; password: string }) {
  const checklist = passwordChecklist(password)
  return (
    <ul id={id} className="grid gap-1 text-xs text-slate-600" aria-label="Requisitos de la contraseña">
      {REQUIREMENTS.map(({ id: key, text }) => {
        const met = checklist[key]
        return (
          <li key={key} className={`flex items-center gap-1.5 ${met ? 'font-medium text-emerald-800' : ''}`}>
            {met ? <Check className="size-3.5" aria-hidden="true" /> : <Circle className="size-3.5" aria-hidden="true" />}
            <span>
              {text}
              <span className="sr-only">{met ? ': cumplido' : ': pendiente'}</span>
            </span>
          </li>
        )
      })}
    </ul>
  )
}
