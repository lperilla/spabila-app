package com.spabila.config;

import com.spabila.application.space.usecase.ActivateSpaceService;
import com.spabila.application.space.usecase.CreateSpaceService;
import com.spabila.application.space.usecase.DeactivateSpaceService;
import com.spabila.application.space.usecase.ListSpacesService;
import com.spabila.application.space.usecase.UpdateSpaceService;
import com.spabila.domain.booking.port.out.BookingPort;
import com.spabila.domain.location.port.out.LocationPort;
import com.spabila.domain.space.port.in.ActivateSpaceUseCase;
import com.spabila.domain.space.port.in.CreateSpaceUseCase;
import com.spabila.domain.space.port.in.DeactivateSpaceUseCase;
import com.spabila.domain.space.port.in.ListSpacesUseCase;
import com.spabila.domain.space.port.in.UpdateSpaceUseCase;
import com.spabila.domain.space.port.out.SpacePort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
class SpaceUseCaseConfig {

    @Bean
    ListSpacesUseCase listSpaces(SpacePort spaces) {
        return new ListSpacesService(spaces);
    }

    @Bean
    CreateSpaceUseCase createSpace(SpacePort spaces, LocationPort locations) {
        return new CreateSpaceService(spaces, locations);
    }

    @Bean
    UpdateSpaceUseCase updateSpace(SpacePort spaces) {
        return new UpdateSpaceService(spaces);
    }

    @Bean
    ActivateSpaceUseCase activateSpace(SpacePort spaces) {
        return new ActivateSpaceService(spaces);
    }

    @Bean
    DeactivateSpaceUseCase deactivateSpace(SpacePort spaces, BookingPort bookings, Clock clock) {
        return new DeactivateSpaceService(spaces, bookings, clock);
    }
}
