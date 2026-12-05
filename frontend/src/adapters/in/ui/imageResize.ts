import { DomainError } from '@/domain/shared/errors'

const ACCEPTED = ['image/jpeg', 'image/png', 'image/webp']
export const ACCEPT_PHOTOS = ACCEPTED.join(',')

const invalidLogo = () => new DomainError('Elige una imagen JPEG, PNG o WebP.', 'INVALID_LOGO')
const invalid = () => new DomainError('Elige una imagen JPEG, PNG o WebP.', 'INVALID_PHOTO')

/**
 * Prepara la foto de perfil en el navegador: recorta al centro un cuadrado y lo reduce a `size` px como JPEG.
 * Así lo que se sube pesa unas decenas de KB aunque la foto original sea enorme. El servidor valida igualmente.
 */
export async function prepareAvatar(file: File, size = 256): Promise<Blob> {
  if (!ACCEPTED.includes(file.type)) throw invalid()
  let bitmap: ImageBitmap
  try {
    bitmap = await createImageBitmap(file)
  } catch {
    throw invalid()
  }
  try {
    const side = Math.min(bitmap.width, bitmap.height)
    const canvas = document.createElement('canvas')
    canvas.width = size
    canvas.height = size
    const context = canvas.getContext('2d')
    if (!context) throw invalid()
    context.drawImage(bitmap, (bitmap.width - side) / 2, (bitmap.height - side) / 2, side, side, 0, 0, size, size)
    const blob = await new Promise<Blob | null>((resolve) => canvas.toBlob(resolve, 'image/jpeg', 0.85))
    if (!blob) throw invalid()
    return blob
  } finally {
    bitmap.close()
  }
}

/**
 * Prepara el logo del sitio en el navegador: lo reduce para que ninguno de sus lados pase de `maxSide` px,
 * sin recortar y conservando la transparencia (PNG). Una imagen ya pequeña se vuelve a codificar igualmente.
 */
export async function prepareLogo(file: File, maxSide = 512): Promise<Blob> {
  if (!ACCEPTED.includes(file.type)) throw invalidLogo()
  let bitmap: ImageBitmap
  try {
    bitmap = await createImageBitmap(file)
  } catch {
    throw invalidLogo()
  }
  try {
    const scale = Math.min(1, maxSide / Math.max(bitmap.width, bitmap.height))
    const canvas = document.createElement('canvas')
    canvas.width = Math.max(1, Math.round(bitmap.width * scale))
    canvas.height = Math.max(1, Math.round(bitmap.height * scale))
    const context = canvas.getContext('2d')
    if (!context) throw invalidLogo()
    context.drawImage(bitmap, 0, 0, canvas.width, canvas.height)
    const blob = await new Promise<Blob | null>((resolve) => canvas.toBlob(resolve, 'image/png'))
    if (!blob) throw invalidLogo()
    return blob
  } finally {
    bitmap.close()
  }
}
