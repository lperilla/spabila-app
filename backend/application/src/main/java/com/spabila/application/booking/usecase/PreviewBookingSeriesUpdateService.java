package com.spabila.application.booking.usecase;

import com.spabila.domain.availability.port.out.LocationSchedulePort;
import com.spabila.domain.booking.command.UpdateBookingSeriesCommand;
import com.spabila.domain.booking.model.SeriesPreview;
import com.spabila.domain.booking.port.in.PreviewBookingSeriesUpdateUseCase;
import com.spabila.domain.booking.port.out.BookingPort;
import com.spabila.domain.booking.service.BookingPolicy;
import com.spabila.domain.location.port.out.LocationPort;
import com.spabila.domain.space.port.out.SpacePort;
import com.spabila.domain.user.port.out.UserPort;

import java.time.Clock;

public class PreviewBookingSeriesUpdateService implements PreviewBookingSeriesUpdateUseCase {

    private final UserPort users;
    private final SpacePort spaces;
    private final LocationPort locations;
    private final LocationSchedulePort schedules;
    private final BookingPort bookings;
    private final BookingPolicy policy;
    private final Clock clock;

    public PreviewBookingSeriesUpdateService(UserPort users, SpacePort spaces, LocationPort locations,
                                             LocationSchedulePort schedules, BookingPort bookings,
                                             BookingPolicy policy, Clock clock) {
        this.users = users;
        this.spaces = spaces;
        this.locations = locations;
        this.schedules = schedules;
        this.bookings = bookings;
        this.policy = policy;
        this.clock = clock;
    }

    @Override
    public SeriesPreview execute(UpdateBookingSeriesCommand command) {
        return SeriesChangePlanner.preview(
                new SeriesChangePlanner(users, spaces, locations, schedules, bookings, policy, clock).plan(command));
    }
}
