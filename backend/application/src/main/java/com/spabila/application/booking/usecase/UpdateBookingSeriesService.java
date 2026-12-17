package com.spabila.application.booking.usecase;

import com.spabila.application.notification.BookingNotifier;
import com.spabila.domain.availability.model.LocationSchedule;
import com.spabila.domain.availability.port.out.LocationSchedulePort;
import com.spabila.domain.booking.command.UpdateBookingSeriesCommand;
import com.spabila.domain.booking.model.Booking;
import com.spabila.domain.booking.model.EditScope;
import com.spabila.domain.booking.port.in.UpdateBookingSeriesUseCase;
import com.spabila.domain.booking.port.out.BookingPort;
import com.spabila.domain.booking.service.BookingPolicy;
import com.spabila.domain.booking.service.SeriesEdit;
import com.spabila.domain.location.model.Location;
import com.spabila.domain.location.port.out.LocationPort;
import com.spabila.domain.notification.port.out.UnitOfWorkPort;
import com.spabila.domain.shared.error.DomainException;
import com.spabila.domain.shared.error.NotFoundException;
import com.spabila.domain.shared.error.RuleViolationException;
import com.spabila.domain.shared.error.SeriesUpdateConflictException;
import com.spabila.domain.shared.error.SeriesUpdateConflictException.Conflict;
import com.spabila.domain.shared.vo.TimeInterval;
import com.spabila.domain.space.model.Space;
import com.spabila.domain.space.port.out.SpacePort;
import com.spabila.domain.user.model.User;
import com.spabila.domain.user.port.out.UserPort;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Modifica una reserva y, según el alcance, las siguientes o todas las de su serie. El conjunto afectado se decide aquí,
 * en el servidor. Las ocurrencias que ya han empezado (histórico) y las canceladas no se tocan nunca. Se valida cada
 * ocurrencia afectada antes de guardar y se guarda todo en una transacción o nada.
 */
public class UpdateBookingSeriesService implements UpdateBookingSeriesUseCase {

    private final UserPort users;
    private final SpacePort spaces;
    private final LocationPort locations;
    private final LocationSchedulePort schedules;
    private final BookingPort bookings;
    private final BookingPolicy policy;
    private final Clock clock;
    private final UnitOfWorkPort unitOfWork;
    private final BookingNotifier notifier;

    public UpdateBookingSeriesService(UserPort users, SpacePort spaces, LocationPort locations,
                                      LocationSchedulePort schedules, BookingPort bookings, BookingPolicy policy,
                                      Clock clock, UnitOfWorkPort unitOfWork, BookingNotifier notifier) {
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
    public List<Booking> execute(UpdateBookingSeriesCommand command) {
        if (command.scope() == null) {
            throw new RuleViolationException("INVALID_SCOPE", "Indica qué reservas quieres modificar");
        }
        User actor = users.findById(command.actorId())
                .orElseThrow(() -> new NotFoundException("User", command.actorId()));
        Booking selected = bookings.findById(command.bookingId())
                .orElseThrow(() -> new NotFoundException("Booking", command.bookingId()));
        selected.requireManagedBy(actor);
        if (command.scope() != EditScope.THIS_OCCURRENCE && !selected.recurring()) {
            throw new RuleViolationException("NOT_RECURRING", "La reserva no forma parte de una serie");
        }

        Instant now = clock.instant();
        Map<Long, Space> spaceCache = new HashMap<>();
        Map<Long, Location> locationCache = new HashMap<>();
        Map<Long, LocationSchedule> scheduleCache = new HashMap<>();

        Space origin = space(spaceCache, selected.spaceId());
        Space destination = space(spaceCache, command.spaceId());
        Location destinationLocation = location(locationCache, destination.locationId());
        if (!destinationLocation.active()) {
            throw new RuleViolationException("LOCATION_INACTIVE", "El lugar no admite reservas");
        }
        var zone = location(locationCache, origin.locationId()).timezone();
        var edit = new SeriesEdit(selected, command.spaceId(), new TimeInterval(command.start(), command.end()),
                command.reason(), command.color(), command.emoji(), zone);

        List<Booking> targets = targets(selected, command.scope(), now);
        for (Booking target : targets) {
            target.requireManagedBy(actor);
        }
        Set<Long> targetIds = targets.stream().map(Booking::id).collect(Collectors.toSet());

        List<Booking> moved = new ArrayList<>();
        List<Conflict> conflicts = new ArrayList<>();
        for (Booking target : targets) {
            try {
                Booking next = edit.applyTo(target, zone, now);
                Space nextSpace = space(spaceCache, next.spaceId());
                Location nextLocation = location(locationCache, nextSpace.locationId());
                if (!nextLocation.active()) {
                    throw new RuleViolationException("LOCATION_INACTIVE", "El lugar no admite reservas");
                }
                policy.validate(nextSpace, next.interval(), now);
                scheduleCache.computeIfAbsent(nextLocation.id(), schedules::load).validate(next.interval());
                moved.add(next);
            } catch (DomainException e) {
                conflicts.add(new Conflict(target.id(), target.interval().start(), e.code()));
            }
        }
        conflicts.addAll(overlaps(moved, targetIds));
        if (!conflicts.isEmpty()) {
            conflicts.sort(Comparator.comparing(Conflict::start).thenComparing(Conflict::bookingId));
            throw new SeriesUpdateConflictException(conflicts);
        }

        // Si las ocurrencias se mueven hacia delante se guardan de la última a la primera (y al revés), para que una
        // no pise transitoriamente el hueco de otra de la misma serie que aún no se ha movido.
        List<Booking> ordered = new ArrayList<>(moved);
        ordered.sort(Comparator.comparing((Booking b) -> b.interval().start()));
        if (edit.movesForward()) {
            Collections.reverse(ordered);
        }
        return unitOfWork.execute(() -> {
            List<Booking> saved = new ArrayList<>(bookings.updateAll(ordered));
            saved.sort(Comparator.comparing((Booking b) -> b.interval().start()));
            notifier.changed(saved, actor); // un solo aviso con una modificación por reserva
            return List.copyOf(saved);
        });
    }

    /** Ocurrencias afectadas por el alcance, por orden de inicio. La seleccionada siempre va incluida. */
    private List<Booking> targets(Booking selected, EditScope scope, Instant now) {
        if (scope == EditScope.THIS_OCCURRENCE) {
            return List.of(selected);
        }
        Instant from = selected.interval().start();
        List<Booking> series = bookings.findConfirmedBySeries(selected.seriesId());
        List<Booking> targets = new ArrayList<>();
        targets.add(selected);
        for (Booking b : series) {
            if (b.id().equals(selected.id()) || !b.interval().start().isAfter(now)) {
                continue; // la seleccionada ya está; el histórico (ya empezado) no se modifica
            }
            if (scope == EditScope.ENTIRE_SERIES || b.interval().start().isAfter(from)) {
                targets.add(b);
            }
        }
        targets.sort(Comparator.comparing((Booking b) -> b.interval().start()));
        return targets;
    }

    /** Choques entre las ocurrencias ya movidas y con reservas ajenas al conjunto afectado. */
    private List<Conflict> overlaps(List<Booking> moved, Set<Long> targetIds) {
        List<Conflict> conflicts = new ArrayList<>();
        for (int i = 0; i < moved.size(); i++) {
            Booking b = moved.get(i);
            boolean clash = bookings.findConfirmedBySpaceBetween(b.spaceId(), b.interval().start(), b.interval().end())
                    .stream().anyMatch(other -> !targetIds.contains(other.id()));
            for (int j = 0; j < moved.size() && !clash; j++) {
                Booking other = moved.get(j);
                clash = i != j && other.spaceId() == b.spaceId() && other.interval().overlaps(b.interval());
            }
            if (clash) {
                conflicts.add(new Conflict(b.id(), b.interval().start(), "SLOT_UNAVAILABLE"));
            }
        }
        return conflicts;
    }

    private Space space(Map<Long, Space> cache, long id) {
        return cache.computeIfAbsent(id, key -> spaces.findById(key)
                .orElseThrow(() -> new NotFoundException("Space", key)));
    }

    private Location location(Map<Long, Location> cache, long id) {
        return cache.computeIfAbsent(id, key -> locations.findById(key)
                .orElseThrow(() -> new NotFoundException("Location", key)));
    }
}
