export interface UpdateSiteNameCommand {
  /** Vacío = quitar el nombre. */
  readonly name: string
}

export interface SetSiteLogoCommand {
  readonly logo: Blob
}
