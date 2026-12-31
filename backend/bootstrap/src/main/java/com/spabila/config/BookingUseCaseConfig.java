package com.spabila.config;

import com.spabila.application.booking.usecase.CancelBookingSeriesService;
import com.spabila.application.notification.BookingNotifier;
import com.spabila.domain.notification.port.out.UnitOfWorkPort;
import com.spabila.application.booking.usecase.CancelBookingService;
import com.spabila.application.booking.usecase.CreateBookingService;
import com.spabila.application.booking.usecase.CreateRecurringBookingService;
import com.spabila.application.booking.usecase.ExtendBookingService;
import com.spabila.application.booking.usecase.FinishBookingService;
import com.spabila.application.booking.usecase.ListCalendarService;
import com.spabila.application.booking.usecase.ListMyBookingsService;
import com.spabila.application.booking.usecase.SearchBookingsService;
import com.spabila.application.booking.usecase.SearchMyBookingsService;
import com.spabila.application.booking.usecase.ListMyBookingSpacesService;
import com.spabila.application.booking.usecase.ListSpaceAgendaService;
import com.spabila.application.booking.usecase.ListUpcomingBookingsService;
import com.spabila.application.booking.usecase.GetBookingSeriesPatternService;
import com.spabila.application.booking.usecase.PreviewBookingSeriesUpdateService;
import com.spabila.application.booking.usecase.PreviewRecurringBookingService;
import com.spabila.application.booking.usecase.UpdateBookingSeriesService;
import com.spabila.application.booking.usecase.UpdateBookingSeriesStyleService;
import com.spabila.application.booking.usecase.UpdateBookingService;
import com.spabila.domain.availability.port.out.LocationSchedulePort;
import com.spabila.domain.booking.port.in.CancelBookingSeriesUseCase;
import com.spabila.domain.booking.port.in.CancelBookingUseCase;
import com.spabila.domain.booking.port.in.CreateBookingUseCase;
import com.spabila.domain.booking.port.in.CreateRecurringBookingUseCase;
import com.spabila.domain.booking.port.in.ExtendBookingUseCase;
import com.spabila.domain.booking.port.in.FinishBookingUseCase;
import com.spabila.domain.booking.port.in.ListCalendarUseCase;
import com.spabila.domain.booking.port.in.ListMyBookingsUseCase;
import com.spabila.domain.booking.port.in.SearchBookingsUseCase;
import com.spabila.domain.booking.port.in.SearchMyBookingsUseCase;
import com.spabila.domain.booking.port.in.ListMyBookingSpacesUseCase;
import com.spabila.domain.booking.port.in.ListSpaceAgendaUseCase;
import com.spabila.domain.booking.port.in.ListUpcomingBookingsUseCase;
import com.spabila.domain.booking.port.in.UpdateBookingSeriesStyleUseCase;
import com.spabila.domain.booking.port.in.GetBookingSeriesPatternUseCase;
import com.spabila.domain.booking.port.in.PreviewBookingSeriesUpdateUseCase;
import com.spabila.domain.booking.port.in.PreviewRecurringBookingUseCase;
import com.spabila.domain.booking.port.in.UpdateBookingSeriesUseCase;
import com.spabila.domain.booking.port.in.UpdateBookingUseCase;
import com.spabila.domain.booking.port.out.BookingPort;
import com.spabila.domain.booking.service.BookingPolicy;
import com.spabila.domain.location.port.out.LocationPort;
import com.spabila.domain.space.port.out.SpacePort;
import com.spabila.domain.user.port.out.UserPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
class BookingUseCaseConfig {

    @Bean
    CreateBookingUseCase createBooking(UserPort users, SpacePort spaces, LocationPort locations,
                                       LocationSchedulePort schedules, BookingPort bookings,
                                       BookingPolicy policy, Clock clock, UnitOfWorkPort unitOfWork,
                                       BookingNotifier notifier) {
        return new CreateBookingService(users, spaces, locations, schedules, bookings, policy, clock, unitOfWork,
                notifier);
    }

    @Bean
    CreateRecurringBookingUseCase createRecurringBooking(UserPort users, SpacePort spaces, LocationPort locations,
                                                         LocationSchedulePort schedules, BookingPort bookings,
                                                         BookingPolicy policy, Clock clock,
                                                         UnitOfWorkPort unitOfWork, BookingNotifier notifier) {
        return new CreateRecurringBookingService(users, spaces, locations, schedules, bookings, policy, clock,
                unitOfWork, notifier);
    }

    @Bean
    CancelBookingSeriesUseCase cancelBookingSeries(UserPort users, BookingPort bookings, Clock clock,
                                                   UnitOfWorkPort unitOfWork, BookingNotifier notifier) {
        return new CancelBookingSeriesService(users, bookings, clock, unitOfWork, notifier);
    }

    @Bean
    UpdateBookingSeriesStyleUseCase updateBookingSeriesStyle(UserPort users, BookingPort bookings, Clock clock,
                                                             UnitOfWorkPort unitOfWork, BookingNotifier notifier) {
        return new UpdateBookingSeriesStyleService(users, bookings, clock, unitOfWork, notifier);
    }

    @Bean
    GetBookingSeriesPatternUseCase getBookingSeriesPattern(UserPort users, SpacePort spaces, LocationPort locations,
                                                           BookingPort bookings, Clock clock) {
        return new GetBookingSeriesPatternService(users, spaces, locations, bookings, clock);
    }

    @Bean
    PreviewBookingSeriesUpdateUseCase previewBookingSeriesUpdate(UserPort users, SpacePort spaces,
                                                                 LocationPort locations, LocationSchedulePort schedules,
                                                                 BookingPort bookings, BookingPolicy policy,
                                                                 Clock clock) {
        return new PreviewBookingSeriesUpdateService(users, spaces, locations, schedules, bookings, policy, clock);
    }

    @Bean
    PreviewRecurringBookingUseCase previewRecurringBooking(UserPort users, SpacePort spaces, LocationPort locations,
                                                           LocationSchedulePort schedules, BookingPort bookings,
                                                           BookingPolicy policy, Clock clock) {
        return new PreviewRecurringBookingService(users, spaces, locations, schedules, bookings, policy, clock);
    }

    @Bean
    UpdateBookingSeriesUseCase updateBookingSeries(UserPort users, SpacePort spaces, LocationPort locations,
                                                   LocationSchedulePort schedules, BookingPort bookings,
                                                   BookingPolicy policy, Clock clock, UnitOfWorkPort unitOfWork,
                                                   BookingNotifier notifier) {
        return new UpdateBookingSeriesService(users, spaces, locations, schedules, bookings, policy, clock,
                unitOfWork, notifier);
    }

    @Bean
    UpdateBookingUseCase updateBooking(UserPort users, SpacePort spaces, LocationPort locations,
                                       LocationSchedulePort schedules, BookingPort bookings,
                                       BookingPolicy policy, Clock clock, UnitOfWorkPort unitOfWork,
                                       BookingNotifier notifier) {
        return new UpdateBookingService(users, spaces, locations, schedules, bookings, policy, clock, unitOfWork,
                notifier);
    }

    @Bean
    ListUpcomingBookingsUseCase listUpcomingBookings(BookingPort bookings, UserPort users, SpacePort spaces,
                                                     LocationPort locations, Clock clock) {
        return new ListUpcomingBookingsService(bookings, users, spaces, locations, clock);
    }

    @Bean
    CancelBookingUseCase cancelBooking(UserPort users, BookingPort bookings, Clock clock, UnitOfWorkPort unitOfWork,
                                       BookingNotifier notifier) {
        return new CancelBookingService(users, bookings, clock, unitOfWork, notifier);
    }

    @Bean
    FinishBookingUseCase finishBooking(UserPort users, BookingPort bookings, Clock clock, UnitOfWorkPort unitOfWork,
                                       BookingNotifier notifier) {
        return new FinishBookingService(users, bookings, clock, unitOfWork, notifier);
    }

    @Bean
    ExtendBookingUseCase extendBooking(UserPort users, SpacePort spaces, LocationSchedulePort schedules,
                                       BookingPort bookings, Clock clock, UnitOfWorkPort unitOfWork,
                                       BookingNotifier notifier) {
        return new ExtendBookingService(users, spaces, schedules, bookings, clock, unitOfWork, notifier);
    }

    @Bean
    ListMyBookingsUseCase listMyBookings(BookingPort bookings, SpacePort spaces, LocationPort locations,
                                         Clock clock) {
        return new ListMyBookingsService(bookings, spaces, locations, clock);
    }

    @Bean
    SearchBookingsUseCase searchBookings(BookingPort bookings, UserPort users, SpacePort spaces,
                                         LocationPort locations, Clock clock) {
        return new SearchBookingsService(bookings, users, spaces, locations, clock);
    }

    @Bean
    SearchMyBookingsUseCase searchMyBookings(BookingPort bookings, SpacePort spaces, LocationPort locations,
                                             Clock clock) {
        return new SearchMyBookingsService(bookings, spaces, locations, clock);
    }

    @Bean
    ListMyBookingSpacesUseCase listMyBookingSpaces(BookingPort bookings, SpacePort spaces, LocationPort locations,
                                                   Clock clock) {
        return new ListMyBookingSpacesService(bookings, spaces, locations, clock);
    }

    @Bean
    ListSpaceAgendaUseCase listSpaceAgenda(BookingPort bookings) {
        return new ListSpaceAgendaService(bookings);
    }

    @Bean
    ListCalendarUseCase listCalendar(BookingPort bookings, UserPort users) {
        return new ListCalendarService(bookings, users);
    }
}
