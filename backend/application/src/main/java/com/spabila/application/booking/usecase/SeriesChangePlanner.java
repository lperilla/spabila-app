package com.spabila.application.booking.usecase;

import com.spabila.domain.availability.model.LocationSchedule;
import com.spabila.domain.availability.port.out.LocationSchedulePort;
import com.spabila.domain.booking.command.UpdateBookingSeriesCommand;
import com.spabila.domain.booking.model.Booking;
import com.spabila.domain.booking.model.ConflictPolicy;
import com.spabila.domain.booking.model.EditScope;
import com.spabila.domain.booking.model.PreviewState;
import com.spabila.domain.booking.model.SeriesPreview;
import com.spabila.domain.booking.model.SeriesPreviewItem;
import com.spabila.domain.booking.service.BookingPolicy;
import com.spabila.domain.booking.service.SeriesEdit;
import com.spabila.domain.booking.port.out.BookingPort;
import com.spabila.domain.location.model.Location;
import com.spabila.domain.location.port.out.LocationPort;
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
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Calcula, sin guardar nada, qué pasaría con cada fecha de una serie al aplicar un cambio (con o sin cambio de
 * patrón) y valida cada una. Lo usan la modificación y su vista previa, para que las dos digan siempre lo mismo.
 * No es un caso de uso: es una pieza de aplicación de uso interno. Una instancia por operación (guarda cachés).
 */
final class SeriesChangePlanner {

    /** Una fecha afectada. {@code existing} es null si se crearía; {@code result} es cómo quedaría (null si CONFLICT sin candidato). */
    record Change(Booking existing, Booking result, PreviewState state, String code, TimeInterval interval) {

        boolean skippable() {
            return state == PreviewState.CONFLICT && ConflictPolicy.isSkippable(code);
        }

        long bookingId() {
            return existing == null ? 0 : existing.id();
        }
    }

    record Plan(User actor, Booking selected, List<Booking> series, List<Booking> targets, List<Change> changes,
                boolean movesForward) {

        List<Change> conflicts() {
            return changes.stream().filter(c -> c.state() == PreviewState.CONFLICT).toList();
        }

        /** Conflictos que impiden guardar con esa política: todos con FAIL; con SKIP, los no omitibles y los de la seleccionada. */
        List<Change> blocking(ConflictPolicy policy) {
            return conflicts().stream()
                    .filter(c -> policy == ConflictPolicy.FAIL || !c.skippable() || isSelected(c))
                    .toList();
        }

        boolean isSelected(Change c) {
            return c.existing() != null && c.existing().id().equals(selected.id());
        }
    }

    private final UserPort users;
    private final SpacePort spaces;
    private final LocationPort locations;
    private final LocationSchedulePort schedules;
    private final BookingPort bookings;
    private final BookingPolicy policy;
    private final Clock clock;

    private final Map<Long, Space> spaceCache = new HashMap<>();
    private final Map<Long, Location> locationCache = new HashMap<>();
    private final Map<Long, LocationSchedule> scheduleCache = new HashMap<>();

    SeriesChangePlanner(UserPort users, SpacePort spaces, LocationPort locations, LocationSchedulePort schedules,
                        BookingPort bookings, BookingPolicy policy, Clock clock) {
        this.users = users;
        this.spaces = spaces;
        this.locations = locations;
        this.schedules = schedules;
        this.bookings = bookings;
        this.policy = policy;
        this.clock = clock;
    }

    Plan plan(UpdateBookingSeriesCommand command) {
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
        if (command.pattern() != null && command.scope() != EditScope.THIS_AND_FOLLOWING) {
            throw new RuleViolationException("INVALID_SCOPE",
                    "El patrón de repetición solo se puede cambiar en «esta reserva y las siguientes»");
        }

        Instant now = clock.instant();
        Space origin = space(selected.spaceId());
        Location destination = location(space(command.spaceId()).locationId());
        if (!destination.active()) {
            throw new RuleViolationException("LOCATION_INACTIVE", "El lugar no admite reservas");
        }
        ZoneId zone = location(origin.locationId()).timezone();
        var interval = new TimeInterval(command.start(), command.end());
        var edit = new SeriesEdit(selected, command.spaceId(), interval, command.reason(), command.color(),
                command.emoji(), zone);

        List<Booking> series = selected.recurring() ? bookings.findConfirmedBySeries(selected.seriesId()) : List.of();
        List<Booking> targets = targets(selected, command.scope(), series, now);
        for (Booking target : targets) {
            target.requireManagedBy(actor);
        }

        List<Change> raw = command.pattern() == null
                ? shifted(targets, edit, zone, now)
                : regenerated(command, selected, targets, edit, interval, zone, now);
        return new Plan(actor, selected, series, targets, validate(raw, targets, now), edit.movesForward());
    }

    /** Sin cambio de patrón: cada ocurrencia afectada se mueve según lo editado. */
    private List<Change> shifted(List<Booking> targets, SeriesEdit edit, ZoneId zone, Instant now) {
        List<Change> raw = new ArrayList<>();
        for (Booking target : targets) {
            try {
                Booking next = edit.applyTo(target, zone, now);
                raw.add(new Change(target, next, PreviewState.KEEP, null, next.interval()));
            } catch (DomainException e) {
                raw.add(new Change(target, null, PreviewState.CONFLICT, e.code(), target.interval()));
            }
        }
        return raw;
    }

    /** Con patrón nuevo: se mantienen las ocurrencias de las fechas que siguen, se crean las nuevas y se cancelan las que sobran. */
    private List<Change> regenerated(UpdateBookingSeriesCommand command, Booking selected, List<Booking> targets,
                                     SeriesEdit edit, TimeInterval first, ZoneId zone, Instant now) {
        List<TimeInterval> candidates = command.pattern().occurrences(first, zone);
        Map<LocalDate, Booking> byDate = targets.stream().collect(Collectors.toMap(
                b -> b.interval().start().atZone(zone).toLocalDate(), b -> b, (a, b) -> a, HashMap::new));
        List<Change> raw = new ArrayList<>();
        for (TimeInterval candidate : candidates) {
            LocalDate date = candidate.start().atZone(zone).toLocalDate();
            Booking existing = byDate.remove(date);
            if (existing == null) {
                Booking created = Booking.newConfirmedInSeries(selected.userId(), command.spaceId(), candidate,
                        command.reason(), selected.seriesId(), command.color(), command.emoji());
                raw.add(new Change(null, created, PreviewState.CREATE, null, candidate));
                continue;
            }
            try {
                Booking next = edit.applyOnDate(existing, date, zone, now);
                raw.add(new Change(existing, next, PreviewState.KEEP, null, next.interval()));
            } catch (DomainException e) {
                raw.add(new Change(existing, null, PreviewState.CONFLICT, e.code(), existing.interval()));
            }
        }
        for (Booking gone : byDate.values()) {
            try {
                raw.add(new Change(gone, gone.cancel(now), PreviewState.CANCEL, null, gone.interval()));
            } catch (DomainException e) {
                raw.add(new Change(gone, null, PreviewState.CONFLICT, e.code(), gone.interval()));
            }
        }
        return raw;
    }

    /** Comprueba cada fecha que quedaría reservada: reglas, horario, cierres y solapes (con otras reservas y entre sí). */
    private List<Change> validate(List<Change> raw, List<Booking> targets, Instant now) {
        Set<Long> ignored = targets.stream().map(Booking::id).collect(Collectors.toSet());
        List<Booking> claimed = new ArrayList<>();
        List<Change> result = new ArrayList<>();
        List<Change> ordered = new ArrayList<>(raw);
        ordered.sort(Comparator.comparing((Change c) -> c.interval().start()));
        for (Change change : ordered) {
            if (change.state() != PreviewState.KEEP && change.state() != PreviewState.CREATE) {
                result.add(change);
                continue;
            }
            String code = violation(change.result(), change.existing(), ignored, claimed, now);
            if (code == null) {
                claimed.add(change.result());
                result.add(change);
            } else {
                result.add(new Change(change.existing(), change.result(), PreviewState.CONFLICT, code, change.interval()));
            }
        }
        return result;
    }

    private String violation(Booking candidate, Booking existing, Set<Long> ignored, List<Booking> claimed, Instant now) {
        Space space = space(candidate.spaceId());
        Location location = location(space.locationId());
        if (!location.active()) {
            return "LOCATION_INACTIVE";
        }
        try {
            boolean timeUnchanged = existing != null && existing.spaceId() == space.id()
                    && existing.interval().equals(candidate.interval());
            policy.validate(space, candidate.interval(), now, timeUnchanged);
            scheduleCache.computeIfAbsent(location.id(), schedules::load).validate(candidate.interval());
        } catch (DomainException e) {
            return e.code();
        }
        boolean busy = bookings.findConfirmedBySpaceBetween(space.id(), candidate.interval().start(),
                        candidate.interval().end()).stream().anyMatch(o -> !ignored.contains(o.id()))
                || claimed.stream().anyMatch(o -> o.spaceId() == space.id() && o.interval().overlaps(candidate.interval()));
        return busy ? "SLOT_UNAVAILABLE" : null;
    }

    /** Ocurrencias afectadas por el alcance (la seleccionada siempre va incluida); el histórico y lo cancelado no. */
    private static List<Booking> targets(Booking selected, EditScope scope, List<Booking> series, Instant now) {
        if (scope == EditScope.THIS_OCCURRENCE) {
            return List.of(selected);
        }
        Instant from = selected.interval().start();
        List<Booking> targets = new ArrayList<>();
        targets.add(selected);
        for (Booking b : series) {
            if (b.id().equals(selected.id()) || !b.interval().start().isAfter(now)) {
                continue;
            }
            if (scope == EditScope.ENTIRE_SERIES || b.interval().start().isAfter(from)) {
                targets.add(b);
            }
        }
        targets.sort(Comparator.comparing((Booking b) -> b.interval().start()));
        return targets;
    }

    static SeriesPreview preview(Plan plan) {
        return new SeriesPreview(plan.changes().stream()
                .map(c -> new SeriesPreviewItem(c.existing() == null ? null : c.existing().id(), c.interval(),
                        c.state(), c.code()))
                .sorted(Comparator.comparing(i -> i.interval().start()))
                .toList());
    }

    static SeriesUpdateConflictException conflict(List<Change> blocking) {
        return new SeriesUpdateConflictException(blocking.stream()
                .map(c -> new Conflict(c.bookingId(), c.interval().start(), c.code()))
                .sorted(Comparator.comparing(Conflict::start).thenComparing(Conflict::bookingId))
                .toList());
    }

    private Space space(long id) {
        return spaceCache.computeIfAbsent(id, key -> spaces.findById(key)
                .orElseThrow(() -> new NotFoundException("Space", key)));
    }

    private Location location(long id) {
        return locationCache.computeIfAbsent(id, key -> locations.findById(key)
                .orElseThrow(() -> new NotFoundException("Location", key)));
    }
}
