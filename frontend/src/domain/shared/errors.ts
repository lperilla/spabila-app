/** Error de negocio o de la API traducido a lenguaje de dominio (el adaptador HTTP lo construye a partir de `code`). */
export class DomainError extends Error {
  constructor(
    message: string,
    readonly code?: string,
    readonly bookingIds?: readonly number[],
  ) {
    super(message)
    this.name = 'DomainError'
  }
}
