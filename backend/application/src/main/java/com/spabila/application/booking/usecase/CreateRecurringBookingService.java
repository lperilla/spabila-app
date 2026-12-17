package com.spabila.application.booking.usecase;

import com.spabila.application.notification.BookingNotifier;
import com.spabila.domain.availability.port.out.LocationSchedulePort;
import com.spabila.domain.booking.command.CreateRecurringBookingCommand;
import com.spabila.domain.booking.model.Booking;
import com.spabila.domain.booking.model.ConflictPolicy;
import com.spabila.domain.booking.model.PreviewState;
import com.spabila.domain.booking.model.RecurrencePattern;
import com.spabila.domain.shared.error.SeriesUpdateConflictException;
import com.spabila.domain.booking.port.in.CreateRecurringBookingUseCase;
import com.spabila.domain.booking.port.out.BookingPort;
import com.spabila.domain.booking.service.BookingPolicy;
import com.spabila.domain.availability.model.LocationSchedule;
import com.spabila.domain.location.model.Location;
import com.spabila.domain.location.port.out.LocationPort;
import com.spabila.domain.notification.port.out.UnitOfWorkPort;
import com.spabila.domain.shared.error.NotFoundException;
import com.spabila.domain.shared.error.RuleViolationException;
import com.spabila.domain.shared.vo.TimeInterval;
import com.spabila.domain.space.model.Space;
import com.spabila.domain.space.port.out.SpacePort;
import com.spabila.domain.user.model.User;
import com.spabila.domain.user.port.out.UserPort;

import java.time.Clock;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class CreateRecurringBookingService implements CreateRecurringBookingUseCase {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final UserPort users;
    private final SpacePort spaces;
    private final LocationPort locations;
    private final LocationSchedulePort schedules;
    private final BookingPort bookings;
    private final BookingPolicy policy;
    private final Clock clock;
    private final UnitOfWorkPort unitOfWork;
    private final BookingNotifier notifier;

    public CreateRecurringBookingService(UserPort users, SpacePort spaces, LocationPort locations,
                                         LocationSchedulePort schedules, BookingPort bookings,
                                         BookingPolicy policy, Clock clock, UnitOfWorkPort unitOfWork,
                                         BookingNotifier notifier) {
        this.users = users;
        this.spaces = spaces;
        this.locations = locations;
        this.schedules = schedules;
        this.bookings = bookings;
        this.policy = policy;
        this.clock = clock;
        this.unitOfWork = unitOfWork;
        this.notifier = notifier;
    }

    @Override
    public List<Booking> execute(CreateRecurringBookingCommand command) {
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

        if (ConflictPolicy.orDefault(command.conflictPolicy()) == ConflictPolicy.SKIP_CONFLICTS) {
            return createSkippingConflicts(command);
        }

        ZoneId zone = location.timezone();
        List<TimeInterval> occurrences = command.pattern().occurrences(
                new TimeInterval(command.start(), command.end()), zone);
        LocationSchedule schedule = schedules.load(location.id());

        List<String> busyDays = new ArrayList<>();
        for (TimeInterval interval : occurrences) {
            String day = interval.start().atZone(zone).format(DAY);
            try {
                policy.validate(space, interval, clock.instant());
                schedule.validate(interval);
            } catch (RuleViolationException e) {
                throw new RuleViolationException(e.code(), e.getMessage() + " (reserva del " + day + ")");
            }
            if (!bookings.findConfirmedBySpaceBetween(space.id(), interval.start(), interval.end()).isEmpty()) {
                busyDays.add(day);
            }
        }
        if (!busyDays.isEmpty()) {
            throw new RuleViolationException("SERIES_CONFLICT",
                    "La sala ya está reservada en estas fechas: " + String.join(", ", busyDays));
        }

        String seriesId = UUID.randomUUID().toString();
        return unitOfWork.execute(() -> {
            List<Booking> created = bookings.createAllIfAvailable(occurrences.stream()
                    .map(interval -> Booking.newConfirmedInSeries(user.id(), space.id(), interval, command.reason(), seriesId,
                            command.color(), command.emoji()))
                    .toList());
            notifier.created(user, created); // un solo aviso para toda la serie
            return created;
        });
    }

    /** Crea solo las fechas sin conflicto; si hay un error no omitible o quedarían menos de 2 reservas, no crea nada. */
    private List<Booking> createSkippingConflicts(CreateRecurringBookingCommand command) {
        var plan = new RecurringSeriesPlanner(users, spaces, locations, schedules, bookings, policy, clock).plan(command);
        var blocking = plan.items().stream()
                .filter(i -> i.state() == PreviewState.CONFLICT && !i.skippable()).toList();
        if (!blocking.isEmpty()) {
            throw new SeriesUpdateConflictException(blocking.stream()
                    .map(i -> new SeriesUpdateConflictException.Conflict(0, i.interval().start(), i.code())).toList());
        }
        List<TimeInterval> free = plan.free();
        if (free.size() < RecurrencePattern.MIN_OCCURRENCES) {
            throw new RuleViolationException("INVALID_RECURRENCE",
                    "Quedarían menos de " + RecurrencePattern.MIN_OCCURRENCES + " reservas tras omitir las fechas en conflicto");
        }
        String seriesId = UUID.randomUUID().toString();
        return unitOfWork.execute(() -> {
            List<Booking> created = bookings.createAllIfAvailable(free.stream()
                    .map(interval -> Booking.newConfirmedInSeries(plan.user().id(), plan.space().id(), interval,
                            command.reason(), seriesId, command.color(), command.emoji()))
                    .toList());
            notifier.created(plan.user(), created);
            return created;
        });
    }
}
