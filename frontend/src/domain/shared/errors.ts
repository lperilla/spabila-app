/** Ocurrencia de una serie que no puede quedar como se pide (`code` = regla incumplida). */
export interface SeriesConflict {
  readonly bookingId: number
  /** Inicio actual de la ocurrencia (ISO). */
  readonly start: string
  readonly code: string
}

/** Error de negocio o de la API traducido a lenguaje de dominio (el adaptador HTTP lo construye a partir de `code`). */
export class DomainError extends Error {
  constructor(
    message: string,
    readonly code?: string,
    readonly bookingIds?: readonly number[],
    readonly conflicts?: readonly SeriesConflict[],
  ) {
    super(message)
    this.name = 'DomainError'
  }
}
