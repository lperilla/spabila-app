import { activateLocationUseCase } from '@/application/location/usecase/activateLocation'
import { activateSpaceUseCase } from '@/application/space/usecase/activateSpace'
import { addClosureUseCase } from '@/application/location/usecase/addClosure'
import { addRecurringClosureUseCase } from '@/application/location/usecase/addRecurringClosure'
import { listCatalogRecurringClosuresUseCase } from '@/application/location/usecase/listCatalogRecurringClosures'
import { listRecurringClosuresUseCase } from '@/application/location/usecase/listRecurringClosures'
import { removeRecurringClosureUseCase } from '@/application/location/usecase/removeRecurringClosure'
import { authenticateUserUseCase } from '@/application/user/usecase/authenticateUser'
import { changePasswordUseCase } from '@/application/user/usecase/changePassword'
import { getMyProfileUseCase } from '@/application/user/usecase/getMyProfile'
import { removeProfilePhotoUseCase } from '@/application/user/usecase/removeProfilePhoto'
import { setProfilePhotoUseCase } from '@/application/user/usecase/setProfilePhoto'
import { updateProfileUseCase } from '@/application/user/usecase/updateProfile'
import { getCaptchaConfigUseCase } from '@/application/user/usecase/getCaptchaConfig'
import { getCurrentUserUseCase } from '@/application/user/usecase/getCurrentUser'
import { logoutUserUseCase } from '@/application/user/usecase/logoutUser'
import { registerUserUseCase } from '@/application/user/usecase/registerUser'
import { cancelBookingUseCase } from '@/application/booking/usecase/cancelBooking'
import { previewRecurringBookingUseCase } from '@/application/booking/usecase/previewRecurringBooking'
import { previewBookingSeriesUpdateUseCase } from '@/application/booking/usecase/previewBookingSeriesUpdate'
import { getBookingSeriesPatternUseCase } from '@/application/booking/usecase/getBookingSeriesPattern'
import { listMyBookingSpacesUseCase } from '@/application/booking/usecase/listMyBookingSpaces'
import { updateBookingSeriesUseCase } from '@/application/booking/usecase/updateBookingSeries'
import { updateBookingSeriesStyleUseCase } from '@/application/booking/usecase/updateBookingSeriesStyle'
import { cancelBookingSeriesUseCase } from '@/application/booking/usecase/cancelBookingSeries'
import { changeUserRoleUseCase } from '@/application/user/usecase/changeUserRole'
import { changeUserStatusUseCase } from '@/application/user/usecase/changeUserStatus'
import { deleteLoginAttemptsUseCase } from '@/application/user/usecase/deleteLoginAttempts'
import { searchLoginAttemptsUseCase } from '@/application/user/usecase/searchLoginAttempts'
import { deleteUserUseCase } from '@/application/user/usecase/deleteUser'
import { resetUserPasswordUseCase } from '@/application/user/usecase/resetUserPassword'
import { createBookingUseCase } from '@/application/booking/usecase/createBooking'
import { createLocationUseCase } from '@/application/location/usecase/createLocation'
import { createRecurringBookingUseCase } from '@/application/booking/usecase/createRecurringBooking'
import { createSpaceUseCase } from '@/application/space/usecase/createSpace'
import { deactivateLocationUseCase } from '@/application/location/usecase/deactivateLocation'
import { deactivateSpaceUseCase } from '@/application/space/usecase/deactivateSpace'
import { extendBookingUseCase } from '@/application/booking/usecase/extendBooking'
import { finishBookingUseCase } from '@/application/booking/usecase/finishBooking'
import { getOpeningHoursUseCase } from '@/application/location/usecase/getOpeningHours'
import { listAgendaUseCase } from '@/application/booking/usecase/listAgenda'
import { listCalendarUseCase } from '@/application/booking/usecase/listCalendar'
import { listCatalogUseCase } from '@/application/location/usecase/listCatalog'
import { listClosuresUseCase } from '@/application/location/usecase/listClosures'
import { listLocationsUseCase } from '@/application/location/usecase/listLocations'
import { listMyBookingsUseCase } from '@/application/booking/usecase/listMyBookings'
import { searchMyBookingsUseCase } from '@/application/booking/usecase/searchMyBookings'
import { listSpacesUseCase } from '@/application/space/usecase/listSpaces'
import { searchBookingsUseCase } from '@/application/booking/usecase/searchBookings'
import { listUpcomingBookingsUseCase } from '@/application/booking/usecase/listUpcomingBookings'
import { listUsersUseCase } from '@/application/user/usecase/listUsers'
import { removeClosureUseCase } from '@/application/location/usecase/removeClosure'
import { replaceOpeningHoursUseCase } from '@/application/location/usecase/replaceOpeningHours'
import { listCatalogClosuresUseCase } from '@/application/location/usecase/listCatalogClosures'
import { getNotificationPreferencesUseCase } from '@/application/notification/usecase/getNotificationPreferences'
import { getNotificationSettingsUseCase } from '@/application/notification/usecase/getNotificationSettings'
import { getNotificationUsageUseCase } from '@/application/notification/usecase/getNotificationUsage'
import { updateNotificationPreferencesUseCase } from '@/application/notification/usecase/updateNotificationPreferences'
import { updateNotificationSettingsUseCase } from '@/application/notification/usecase/updateNotificationSettings'
import { getSiteInfoUseCase } from '@/application/site/usecase/getSiteInfo'
import { removeSiteLogoUseCase } from '@/application/site/usecase/removeSiteLogo'
import { setSiteLogoUseCase } from '@/application/site/usecase/setSiteLogo'
import { updateSiteNameUseCase } from '@/application/site/usecase/updateSiteName'
import { updateBookingUseCase } from '@/application/booking/usecase/updateBooking'
import { updateLocationUseCase } from '@/application/location/usecase/updateLocation'
import { updateSpaceUseCase } from '@/application/space/usecase/updateSpace'
import { HttpBookingAdapter } from '@/adapters/out/http-api/HttpBookingAdapter'
import { HttpCatalogAdapter } from '@/adapters/out/http-api/HttpCatalogAdapter'
import { HttpClosureAdapter } from '@/adapters/out/http-api/HttpClosureAdapter'
import { httpRequest, type HttpClient } from '@/adapters/out/http-api/HttpClient'
import { HttpLocationAdapter } from '@/adapters/out/http-api/HttpLocationAdapter'
import { HttpLoginAttemptAdapter } from '@/adapters/out/http-api/HttpLoginAttemptAdapter'
import { HttpNotificationAdapter } from '@/adapters/out/http-api/HttpNotificationAdapter'
import { HttpOpeningHoursAdapter } from '@/adapters/out/http-api/HttpOpeningHoursAdapter'
import { HttpProfileAdapter } from '@/adapters/out/http-api/HttpProfileAdapter'
import { HttpSessionAdapter } from '@/adapters/out/http-api/HttpSessionAdapter'
import { HttpSiteAdapter } from '@/adapters/out/http-api/HttpSiteAdapter'
import { HttpSpaceAdapter } from '@/adapters/out/http-api/HttpSpaceAdapter'
import { HttpUserAdapter } from '@/adapters/out/http-api/HttpUserAdapter'

/** Raíz de composición: único sitio que une adaptadores con casos de uso (equivale a los `*UseCaseConfig` del backend). */
export function createUseCases(http: HttpClient = httpRequest) {
  const bookings = new HttpBookingAdapter(http)
  const catalog = new HttpCatalogAdapter(http)
  const locations = new HttpLocationAdapter(http)
  const hours = new HttpOpeningHoursAdapter(http)
  const closures = new HttpClosureAdapter(http)
  const spaces = new HttpSpaceAdapter(http)
  const users = new HttpUserAdapter(http)
  const session = new HttpSessionAdapter(http)
  const profile = new HttpProfileAdapter(http)
  const site = new HttpSiteAdapter(http)
  const loginAttempts = new HttpLoginAttemptAdapter(http)
  const notifications = new HttpNotificationAdapter(http)
  return {
    authenticateUser: authenticateUserUseCase(session),
    getCaptchaConfig: getCaptchaConfigUseCase(session),
    getCurrentUser: getCurrentUserUseCase(session),
    logoutUser: logoutUserUseCase(session),
    registerUser: registerUserUseCase(users),
    activateLocation: activateLocationUseCase(locations),
    activateSpace: activateSpaceUseCase(spaces),
    addClosure: addClosureUseCase(closures),
    addRecurringClosure: addRecurringClosureUseCase(closures),
    cancelBooking: cancelBookingUseCase(bookings),
    cancelBookingSeries: cancelBookingSeriesUseCase(bookings),
    changePassword: changePasswordUseCase(profile),
    changeUserRole: changeUserRoleUseCase(users),
    changeUserStatus: changeUserStatusUseCase(users),
    deleteLoginAttempts: deleteLoginAttemptsUseCase(loginAttempts),
    deleteUser: deleteUserUseCase(users),
    resetUserPassword: resetUserPasswordUseCase(users),
    createBooking: createBookingUseCase(bookings),
    createLocation: createLocationUseCase(locations),
    createRecurringBooking: createRecurringBookingUseCase(bookings),
    createSpace: createSpaceUseCase(spaces),
    deactivateLocation: deactivateLocationUseCase(locations),
    deactivateSpace: deactivateSpaceUseCase(spaces),
    extendBooking: extendBookingUseCase(bookings),
    finishBooking: finishBookingUseCase(bookings),
    getMyProfile: getMyProfileUseCase(profile),
    getNotificationPreferences: getNotificationPreferencesUseCase(notifications),
    getNotificationSettings: getNotificationSettingsUseCase(notifications),
    getNotificationUsage: getNotificationUsageUseCase(notifications),
    updateNotificationPreferences: updateNotificationPreferencesUseCase(notifications),
    updateNotificationSettings: updateNotificationSettingsUseCase(notifications),
    getSiteInfo: getSiteInfoUseCase(site),
    getOpeningHours: getOpeningHoursUseCase(hours),
    listAgenda: listAgendaUseCase(bookings),
    listCalendar: listCalendarUseCase(bookings),
    listCatalog: listCatalogUseCase(catalog),
    listCatalogClosures: listCatalogClosuresUseCase(catalog),
    listCatalogRecurringClosures: listCatalogRecurringClosuresUseCase(catalog),
    listClosures: listClosuresUseCase(closures),
    listRecurringClosures: listRecurringClosuresUseCase(closures),
    listLocations: listLocationsUseCase(locations),
    listMyBookings: listMyBookingsUseCase(bookings),
    listSpaces: listSpacesUseCase(spaces),
    listUpcomingBookings: listUpcomingBookingsUseCase(bookings),
    searchBookings: searchBookingsUseCase(bookings),
    listUsers: listUsersUseCase(users),
    removeSiteLogo: removeSiteLogoUseCase(site),
    removeProfilePhoto: removeProfilePhotoUseCase(profile),
    removeClosure: removeClosureUseCase(closures),
    removeRecurringClosure: removeRecurringClosureUseCase(closures),
    searchLoginAttempts: searchLoginAttemptsUseCase(loginAttempts),
    searchMyBookings: searchMyBookingsUseCase(bookings),
    replaceOpeningHours: replaceOpeningHoursUseCase(hours),
    setSiteLogo: setSiteLogoUseCase(site),
    setProfilePhoto: setProfilePhotoUseCase(profile),
    updateBooking: updateBookingUseCase(bookings),
    listMyBookingSpaces: listMyBookingSpacesUseCase(bookings),
    previewRecurringBooking: previewRecurringBookingUseCase(bookings),
    previewBookingSeriesUpdate: previewBookingSeriesUpdateUseCase(bookings),
    getBookingSeriesPattern: getBookingSeriesPatternUseCase(bookings),
    updateBookingSeries: updateBookingSeriesUseCase(bookings),
    updateBookingSeriesStyle: updateBookingSeriesStyleUseCase(bookings),
    updateLocation: updateLocationUseCase(locations),
    updateProfile: updateProfileUseCase(profile),
    updateSiteName: updateSiteNameUseCase(site),
    updateSpace: updateSpaceUseCase(spaces),
  }
}

export type UseCases = ReturnType<typeof createUseCases>
