/** Dirección de la foto de una persona. La versión cambia con cada foto nueva y evita ver una antigua de la caché. */
export const photoUrl = (userId: number, hasPhoto?: boolean, version?: number | null): string | undefined =>
  hasPhoto ? `/api/users/${userId}/photo?v=${version ?? 0}` : undefined
