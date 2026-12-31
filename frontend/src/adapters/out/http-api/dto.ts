/** Forma exacta de las respuestas de la API REST. Solo la conocen los adaptadores de este paquete. */

export interface MyBookingDto {
  id: number
  spaceId: number
  spaceName: string
  locationId: number
  locationName: string
  timezone: string
  start: string
  end: string
  reason?: string
  recurring?: boolean
  status: 'CONFIRMED' | 'CANCELLED'
  color?: string | null
  emoji?: string | null
}

export interface SeriesPreviewDto {
  items: {
    bookingId: number | null
    start: string
    end: string
    state: 'KEEP' | 'CREATE' | 'CANCEL' | 'CONFLICT'
    code: string | null
    skippable: boolean
  }[]
  hasConflicts: boolean
  hasBlockingConflicts: boolean
}

export interface SeriesPatternDto {
  pattern: { intervalWeeks: number; daysOfWeek: import('@/domain/shared/time').Day[]; until: string } | null
}

export interface MyBookingSpaceDto {
  spaceId: number
  spaceName: string
  locationId: number
  locationName: string
}

export interface MyBookingsPageDto {
  items: MyBookingDto[]
  page: number
  size: number
  total: number
}

export interface BusySlotDto {
  start: string
  end: string
}

export interface CalendarEntryDto {
  id: number | null
  spaceId: number
  start: string
  end: string
  manageable: boolean
  bookedBy: string
  reason?: string | null
  recurring?: boolean
  color?: string | null
  emoji?: string | null
}

export interface CreatedBookingDto {
  id: number
}

export interface CatalogSpaceDto {
  id: number
  name: string
  description?: string
  capacity: number
  minBookingMinutes: number
}

export interface CatalogClosureDto {
  start: string
  end: string
  reason?: string | null
}

export interface CatalogLocationDto {
  id: number
  name: string
  description?: string
  address?: string
  timezone: string
  openingHours: { day: string; open: string; close: string }[]
  spaces: CatalogSpaceDto[]
}

export interface ManagedLocationDto {
  id: number
  name: string
  description?: string
  address?: string
  timezone: string
  active: boolean
}

export interface SlotDto {
  day: string
  open: string
  close: string
}

export interface ClosureDto {
  id: number
  start: string
  end: string
  reason?: string
}

export interface CatalogRecurringClosureDto {
  days: string[]
  start: string
  end: string
  validFrom?: string | null
  validUntil?: string | null
  reason?: string | null
}

export interface RecurringClosureDto extends CatalogRecurringClosureDto {
  id: number
}

export interface ManagedSpaceDto {
  id: number
  locationId: number
  name: string
  description?: string
  capacity: number
  minBookingMinutes: number
  active: boolean
}

export interface ManagedUserDto {
  id: number
  email: string
  fullName: string
  role: 'SUPER_ADMIN' | 'ADMIN' | 'USER'
  status: 'PENDING' | 'ACTIVE' | 'REJECTED' | 'BLOCKED'
}

export interface LoginAttemptDto {
  email: string
  failures: number
  lastFailureAt: string
  lockedUntil?: string | null
  locked: boolean
}

export interface LoginAttemptsPageDto {
  items: LoginAttemptDto[]
  page: number
  size: number
  total: number
}

export interface DeletedDto {
  deleted: number
}

export interface UpcomingBookingDto {
  id: number
  userEmail: string
  userName: string
  spaceName: string
  locationName: string
  start: string
  end: string
  reason?: string
  color?: string | null
  emoji?: string | null
}

export interface UpcomingBookingsPageDto {
  items: UpcomingBookingDto[]
  page: number
  size: number
  total: number
}

export interface CaptchaConfigDto {
  enabled: boolean
  siteKey?: string | null
}

export interface CurrentUserDto {
  id: number
  email: string
  fullName: string
  role: 'SUPER_ADMIN' | 'ADMIN' | 'USER'
  hasPhoto?: boolean
  photoVersion?: number | null
  mustChangePassword?: boolean
}

export interface TemporaryPasswordDto {
  temporaryPassword: string
}

export interface ProfileDto {
  id: number
  email: string
  fullName: string
  phone?: string | null
  jobTitle?: string | null
  role: 'SUPER_ADMIN' | 'ADMIN' | 'USER'
  hasPhoto: boolean
  photoVersion?: number | null
}

export interface SiteDto {
  name?: string | null
  hasLogo: boolean
  logoVersion?: number | null
}

export interface RegistrationDto {
  status: 'PENDING' | 'ACTIVE' | 'REJECTED' | 'BLOCKED'
}

export interface NotificationPreferencesDto {
  notifyOwnActions: boolean
  notifyBookings: boolean
  attachInvite: boolean
  notifyAdminAlerts: boolean
}

export interface NotificationSettingsDto {
  emailsEnabled: boolean
  bookingsEnabled: boolean
  adminAlertsEnabled: boolean
}

export interface NotificationUsageDto {
  sentLast24Hours: number
  sentLast14Days: number
}
