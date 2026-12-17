package com.spabila.application.booking.usecase;

import com.spabila.domain.availability.model.LocationSchedule;
import com.spabila.domain.availability.port.out.LocationSchedulePort;
import com.spabila.domain.booking.command.CreateRecurringBookingCommand;
import com.spabila.domain.booking.model.PreviewState;
import com.spabila.domain.booking.model.SeriesPreview;
import com.spabila.domain.booking.model.SeriesPreviewItem;
import com.spabila.domain.booking.port.out.BookingPort;
import com.spabila.domain.booking.service.BookingPolicy;
import com.spabila.domain.location.model.Location;
import com.spabila.domain.location.port.out.LocationPort;
import com.spabila.domain.shared.error.DomainException;
import com.spabila.domain.shared.error.NotFoundException;
import com.spabila.domain.shared.error.RuleViolationException;
import com.spabila.domain.shared.vo.TimeInterval;
import com.spabila.domain.space.model.Space;
import com.spabila.domain.space.port.out.SpacePort;
import com.spabila.domain.user.model.User;
import com.spabila.domain.user.port.out.UserPort;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;

/** Calcula las fechas de una serie nueva y cuáles tienen conflicto, sin guardar nada. Lo usan la creación y su vista previa. */
final class RecurringSeriesPlanner {

    record Plan(User user, Space space, List<SeriesPreviewItem> items) {

        SeriesPreview preview() {
            return new SeriesPreview(items);
        }

        List<TimeInterval> free() {
            return items.stream().filter(i -> i.state() == PreviewState.CREATE).map(SeriesPreviewItem::interval).toList();
        }
    }

    private final UserPort users;
    private final SpacePort spaces;
    private final LocationPort locations;
    private final LocationSchedulePort schedules;
    private final BookingPort bookings;
    private final BookingPolicy policy;
    private final Clock clock;

    RecurringSeriesPlanner(UserPort users, SpacePort spaces, LocationPort locations, LocationSchedulePort schedules,
                           BookingPort bookings, BookingPolicy policy, Clock clock) {
        this.users = users;
        this.spaces = spaces;
        this.locations = locations;
        this.schedules = schedules;
        this.bookings = bookings;
        this.policy = policy;
        this.clock = clock;
    }

    Plan plan(CreateRecurringBookingCommand command) {
        User user = users.findById(command.userId())
                .orElseThrow(() -> new NotFoundException("User", command.userId()));
        if (!user.isActive()) {
            throw new RuleViolationException("USER_NOT_ACTIVE", "Tu cuenta no puede crear reservas");
        }
        Space space = spaces.findById(command.spaceId())
                .orElseThrow(() -> new NotFoundException("Space", command.spaceId()));
        Location location = locations.findById(space.locationId())
                .orElseThrow(() -> new NotFoundException("Location", space.locationId()));
        if (!location.active()) {
            throw new RuleViolationException("LOCATION_INACTIVE", "El lugar no admite reservas");
        }
        List<TimeInterval> occurrences = command.pattern().occurrences(
                new TimeInterval(command.start(), command.end()), location.timezone());
        LocationSchedule schedule = schedules.load(location.id());

        List<SeriesPreviewItem> items = new ArrayList<>();
        for (TimeInterval interval : occurrences) {
            String code = null;
            try {
                policy.validate(space, interval, clock.instant());
                schedule.validate(interval);
            } catch (DomainException e) {
                code = e.code();
            }
            if (code == null && !bookings.findConfirmedBySpaceBetween(space.id(), interval.start(), interval.end())
                    .isEmpty()) {
                code = "SLOT_UNAVAILABLE";
            }
            items.add(new SeriesPreviewItem(null, interval, code == null ? PreviewState.CREATE : PreviewState.CONFLICT, code));
        }
        return new Plan(user, space, items);
    }
}
