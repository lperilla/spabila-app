package com.spabila.application.booking.usecase;

import com.spabila.application.notification.BookingNotifier;
import com.spabila.domain.availability.port.out.LocationSchedulePort;
import com.spabila.domain.booking.command.UpdateBookingSeriesCommand;
import com.spabila.domain.booking.model.Booking;
import com.spabila.domain.booking.model.ConflictPolicy;
import com.spabila.domain.booking.model.PreviewState;
import com.spabila.domain.booking.model.RecurrencePattern;
import com.spabila.domain.booking.port.in.UpdateBookingSeriesUseCase;
import com.spabila.domain.booking.port.out.BookingPort;
import com.spabila.domain.booking.service.BookingPolicy;
import com.spabila.domain.location.port.out.LocationPort;
import com.spabila.domain.notification.port.out.UnitOfWorkPort;
import com.spabila.domain.shared.error.RuleViolationException;
import com.spabila.domain.space.port.out.SpacePort;
import com.spabila.domain.user.port.out.UserPort;

import java.time.Clock;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Modifica una reserva y, según el alcance, las siguientes o todas las de su serie; con «esta y las siguientes» puede
 * además redefinir el patrón (se crean las fechas nuevas y se cancelan las que ya no están). El conjunto afectado se
 * decide aquí, en el servidor. Lo ya empezado y lo cancelado no se toca nunca. Se valida cada fecha antes de guardar y
 * se guarda todo en una transacción o nada. Con {@code SKIP_CONFLICTS} se omiten las fechas con conflicto puntual
 * (sala ocupada o cierre): una nueva no se crea y una existente se deja como está.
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
        var plan = new SeriesChangePlanner(users, spaces, locations, schedules, bookings, policy, clock).plan(command);
        ConflictPolicy conflictPolicy = ConflictPolicy.orDefault(command.conflictPolicy());
        var blocking = plan.blocking(conflictPolicy);
        if (!blocking.isEmpty()) {
            throw SeriesChangePlanner.conflict(blocking);
        }

        List<Booking> kept = new ArrayList<>();
        List<Booking> created = new ArrayList<>();
        List<Booking> cancelled = new ArrayList<>();
        int skippedExisting = 0;
        for (var change : plan.changes()) {
            switch (change.state()) {
                case KEEP -> kept.add(change.result());
                case CREATE -> created.add(change.result());
                case CANCEL -> cancelled.add(change.result());
                case CONFLICT -> skippedExisting += change.existing() == null ? 0 : 1;
            }
        }
        requireMinimumSeries(command, plan, kept.size() + created.size() + skippedExisting);

        // Hacia delante se guardan de la última a la primera (y al revés): una no pisa el hueco de otra aún sin mover.
        kept.sort(Comparator.comparing((Booking b) -> b.interval().start()));
        if (plan.movesForward()) {
            Collections.reverse(kept);
        }
        return unitOfWork.execute(() -> {
            List<Booking> savedCancelled = cancelled.isEmpty() ? List.of() : bookings.updateAll(cancelled);
            List<Booking> changed = new ArrayList<>();
            if (!kept.isEmpty()) {
                changed.addAll(bookings.updateAll(kept));
            }
            if (!created.isEmpty()) {
                changed.addAll(bookings.createAllIfAvailable(created));
            }
            changed.sort(Comparator.comparing((Booking b) -> b.interval().start()));
            if (!changed.isEmpty()) {
                notifier.changed(changed, plan.actor()); // un aviso con una modificación por reserva
            }
            if (!savedCancelled.isEmpty()) {
                notifier.cancelled(savedCancelled, plan.actor());
            }
            return List.copyOf(changed);
        });
    }

    /** Al cambiar el patrón o omitir fechas, la serie no puede quedarse con menos de 2 reservas. */
    private static void requireMinimumSeries(UpdateBookingSeriesCommand command, SeriesChangePlanner.Plan plan,
                                             int affectedRemaining) {
        boolean skipped = plan.changes().stream().anyMatch(c -> c.state() == PreviewState.CONFLICT);
        if (command.pattern() == null && !skipped) {
            return;
        }
        int untouched = plan.series().size() - plan.targets().size();
        if (untouched + affectedRemaining < RecurrencePattern.MIN_OCCURRENCES) {
            throw new RuleViolationException("INVALID_RECURRENCE",
                    "La serie debe tener al menos " + RecurrencePattern.MIN_OCCURRENCES + " reservas");
        }
    }
}
