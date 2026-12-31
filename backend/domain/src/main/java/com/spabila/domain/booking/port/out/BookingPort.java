package com.spabila.domain.booking.port.out;

import com.spabila.domain.booking.model.Booking;
import com.spabila.domain.booking.model.BookingSearchCriteria;
import com.spabila.domain.shared.vo.PageResult;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface BookingPort {

    /**
     * Guarda la reserva de forma atómica solo si el hueco está libre.
     *
     * @throws com.spabila.domain.shared.error.RuleViolationException con código SLOT_UNAVAILABLE
     *         si solapa con otra reserva confirmada del mismo espacio
     */
    Booking createIfAvailable(Booking booking);

    /**
     * Guarda todas las reservas en una única transacción: o se guardan todas o ninguna.
     *
     * @throws com.spabila.domain.shared.error.RuleViolationException con código SLOT_UNAVAILABLE
     *         si alguna solapa con otra reserva confirmada del mismo espacio
     */
    List<Booking> createAllIfAvailable(List<Booking> bookings);

    /** Reservas confirmadas de una serie recurrente, por orden de inicio. */
    List<Booking> findConfirmedBySeries(String seriesId);

    /** Guarda los cambios de varias reservas existentes en una única transacción. */
    List<Booking> updateAll(List<Booking> bookings);

    /** Reservas confirmadas del espacio que terminan después de {@code from}. */
    List<Booking> findFutureConfirmedBySpace(long spaceId, Instant from);

    /** Reservas confirmadas de cualquier espacio del lugar que terminan después de {@code from}. */
    List<Booking> findFutureConfirmedByLocation(long locationId, Instant from);

    /** Todas las reservas confirmadas que terminan después de {@code from}, por orden de inicio. */
    List<Booking> findUpcoming(Instant from);

    /** Reservas confirmadas de cualquier espacio del lugar que se solapan con [from, to), por orden de inicio. */
    List<Booking> findConfirmedByLocationBetween(long locationId, Instant from, Instant to);

    Optional<Booking> findById(long id);

    /** Reservas confirmadas del usuario que terminan después de {@code from}, por orden de inicio. */
    List<Booking> findConfirmedByUser(long userId, Instant from);

    /** Una página de reservas del usuario que cumplen los filtros; {@code now} separa próximas de pasadas. */
    PageResult<Booking> search(long userId, BookingSearchCriteria criteria, Instant now);

    /** Una página de reservas de cualquier persona que cumplen los filtros (administración). */
    PageResult<Booking> searchAll(BookingSearchCriteria criteria, Instant now);

    /** Ids de las salas con alguna reserva del usuario que cumple los filtros (ignora sala, orden y página). */
    java.util.Set<Long> findSpaceIds(long userId, BookingSearchCriteria criteria, Instant now);

    /** Reservas confirmadas del espacio que se solapan con [from, to), por orden de inicio. */
    List<Booking> findConfirmedBySpaceBetween(long spaceId, Instant from, Instant to);

    /**
     * Guarda los cambios de una reserva existente (cancelar, acortar, alargar).
     *
     * @throws com.spabila.domain.shared.error.RuleViolationException con código SLOT_UNAVAILABLE
     *         si el nuevo intervalo solapa con otra reserva confirmada del mismo espacio
     */
    Booking update(Booking booking);

    /** Borra todas las reservas del usuario (pasadas, futuras y de series). */
    void deleteByUser(long userId);
}
