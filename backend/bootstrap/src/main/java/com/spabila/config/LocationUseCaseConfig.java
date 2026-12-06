package com.spabila.config;

import com.spabila.application.location.usecase.ActivateLocationService;
import com.spabila.application.location.usecase.AddClosureService;
import com.spabila.application.location.usecase.AddRecurringClosureService;
import com.spabila.application.location.usecase.ListRecurringClosuresService;
import com.spabila.application.location.usecase.RemoveRecurringClosureService;
import com.spabila.application.location.usecase.CreateLocationService;
import com.spabila.application.location.usecase.DeactivateLocationService;
import com.spabila.application.location.usecase.GetOpeningHoursService;
import com.spabila.application.location.usecase.ListCatalogService;
import com.spabila.application.location.usecase.ListClosuresService;
import com.spabila.application.location.usecase.ListLocationsService;
import com.spabila.application.location.usecase.RemoveClosureService;
import com.spabila.application.location.usecase.ReplaceOpeningHoursService;
import com.spabila.application.location.usecase.UpdateLocationService;
import com.spabila.domain.availability.port.out.LocationSchedulePort;
import com.spabila.domain.booking.port.out.BookingPort;
import com.spabila.domain.location.port.in.ActivateLocationUseCase;
import com.spabila.domain.location.port.in.AddClosureUseCase;
import com.spabila.domain.location.port.in.AddRecurringClosureUseCase;
import com.spabila.domain.location.port.in.ListRecurringClosuresUseCase;
import com.spabila.domain.location.port.in.RemoveRecurringClosureUseCase;
import com.spabila.domain.location.port.in.CreateLocationUseCase;
import com.spabila.domain.location.port.in.DeactivateLocationUseCase;
import com.spabila.domain.location.port.in.GetOpeningHoursUseCase;
import com.spabila.domain.location.port.in.ListCatalogUseCase;
import com.spabila.domain.location.port.in.ListClosuresUseCase;
import com.spabila.domain.location.port.in.ListLocationsUseCase;
import com.spabila.domain.location.port.in.RemoveClosureUseCase;
import com.spabila.domain.location.port.in.ReplaceOpeningHoursUseCase;
import com.spabila.domain.location.port.in.UpdateLocationUseCase;
import com.spabila.domain.location.port.out.ClosurePort;
import com.spabila.domain.location.port.out.LocationPort;
import com.spabila.domain.location.port.out.OpeningHoursPort;
import com.spabila.domain.location.port.out.RecurringClosurePort;
import com.spabila.domain.space.port.out.SpacePort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
class LocationUseCaseConfig {

    @Bean
    ListLocationsUseCase listLocations(LocationPort locations) {
        return new ListLocationsService(locations);
    }

    @Bean
    CreateLocationUseCase createLocation(LocationPort locations) {
        return new CreateLocationService(locations);
    }

    @Bean
    UpdateLocationUseCase updateLocation(LocationPort locations) {
        return new UpdateLocationService(locations);
    }

    @Bean
    ActivateLocationUseCase activateLocation(LocationPort locations) {
        return new ActivateLocationService(locations);
    }

    @Bean
    DeactivateLocationUseCase deactivateLocation(LocationPort locations, BookingPort bookings, Clock clock) {
        return new DeactivateLocationService(locations, bookings, clock);
    }

    @Bean
    GetOpeningHoursUseCase getOpeningHours(LocationSchedulePort schedules) {
        return new GetOpeningHoursService(schedules);
    }

    @Bean
    ReplaceOpeningHoursUseCase replaceOpeningHours(LocationSchedulePort schedules, OpeningHoursPort hours,
                                                   BookingPort bookings, Clock clock) {
        return new ReplaceOpeningHoursService(schedules, hours, bookings, clock);
    }

    @Bean
    ListClosuresUseCase listClosures(LocationSchedulePort schedules, ClosurePort closures) {
        return new ListClosuresService(schedules, closures);
    }

    @Bean
    AddClosureUseCase addClosure(LocationSchedulePort schedules, ClosurePort closures,
                                 BookingPort bookings, Clock clock) {
        return new AddClosureService(schedules, closures, bookings, clock);
    }

    @Bean
    RemoveClosureUseCase removeClosure(ClosurePort closures) {
        return new RemoveClosureService(closures);
    }

    @Bean
    ListRecurringClosuresUseCase listRecurringClosures(LocationSchedulePort schedules,
                                                       RecurringClosurePort closures, Clock clock) {
        return new ListRecurringClosuresService(schedules, closures, clock);
    }

    @Bean
    AddRecurringClosureUseCase addRecurringClosure(LocationSchedulePort schedules, RecurringClosurePort closures,
                                                   BookingPort bookings, Clock clock) {
        return new AddRecurringClosureService(schedules, closures, bookings, clock);
    }

    @Bean
    RemoveRecurringClosureUseCase removeRecurringClosure(RecurringClosurePort closures) {
        return new RemoveRecurringClosureService(closures);
    }

    @Bean
    ListCatalogUseCase listCatalog(LocationPort locations, SpacePort spaces, OpeningHoursPort hours) {
        return new ListCatalogService(locations, spaces, hours);
    }
}
