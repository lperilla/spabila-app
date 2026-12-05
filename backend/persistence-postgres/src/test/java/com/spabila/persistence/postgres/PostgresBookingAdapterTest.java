package com.spabila.persistence.postgres;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.spabila.domain.booking.model.Booking;
import com.spabila.domain.booking.model.BookingStatus;
import com.spabila.domain.shared.error.RuleViolationException;
import com.spabila.domain.shared.vo.TimeInterval;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

@RequiresPostgres
class PostgresBookingAdapterTest extends PostgresTestSupport {

    private static final Instant T0 = Instant.parse("2030-02-01T09:00:00Z");

    @Autowired
    PostgresBookingAdapter bookings;

    long userId;
    long otherUserId;
    long locationId;
    long spaceId;
    long otherSpaceId;

    @BeforeEach
    void data() {
        userId = newUser("a@example.com").id();
        otherUserId = newUser("b@example.com").id();
        locationId = newLocation().id();
        spaceId = newSpace(locationId, "Sala 1").id();
        otherSpaceId = newSpace(locationId, "Sala 2").id();
    }

    private static TimeInterval hours(int fromHour, int toHour) {
        return new TimeInterval(T0.plusSeconds(fromHour * 3600L), T0.plusSeconds(toHour * 3600L));
    }

    private Booking book(long space, TimeInterval interval) {
        return bookings.createIfAvailable(Booking.newConfirmed(userId, space, interval, "motivo"));
    }

    @Test
    void guardaYDevuelveElIdentificador() {
        Booking saved = book(spaceId, hours(0, 1));

        assertThat(saved.id()).isNotNull();
        assertThat(bookings.findById(saved.id())).contains(saved);
        assertThat(saved.status()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(saved.reason()).isEqualTo("motivo");
    }

    @Test
    void unSolapeLoRechazaLaBaseDeDatosComoSlotUnavailable() {
        book(spaceId, hours(0, 2));

        assertThatThrownBy(() -> book(spaceId, hours(1, 3)))
                .isInstanceOfSatisfying(RuleViolationException.class,
                        e -> assertThat(e.code()).isEqualTo("SLOT_UNAVAILABLE"));
    }

    @Test
    void reservasConsecutivasNoSeSolapan() {
        book(spaceId, hours(0, 1));

        assertThat(book(spaceId, hours(1, 2)).id()).isNotNull();
    }

    @Test
    void elMismoTramoEnOtroEspacioEsValido() {
        book(spaceId, hours(0, 1));

        assertThat(book(otherSpaceId, hours(0, 1)).id()).isNotNull();
    }

    @Test
    void unaReservaCanceladaNoBloqueaElHueco() {
        Booking first = book(spaceId, hours(0, 1));
        bookings.update(first.cancel(T0.minusSeconds(3600)));

        assertThat(book(spaceId, hours(0, 1)).id()).isNotNull();
        assertThat(bookings.findById(first.id()).orElseThrow().status()).isEqualTo(BookingStatus.CANCELLED);
    }

    @Test
    void noSePuedeReactivarUnaCanceladaSiElHuecoYaEstaOcupado() {
        Booking first = book(spaceId, hours(0, 1));
        Booking cancelled = bookings.update(first.cancel(T0.minusSeconds(3600)));
        book(spaceId, hours(0, 1));

        Booking reactivated = new Booking(cancelled.id(), userId, spaceId, cancelled.interval(),
                BookingStatus.CONFIRMED, "motivo", null);

        assertThatThrownBy(() -> bookings.update(reactivated))
                .isInstanceOfSatisfying(RuleViolationException.class,
                        e -> assertThat(e.code()).isEqualTo("SLOT_UNAVAILABLE"));
    }

    @Test
    void ampliarUnaReservaContraOtraSeRechaza() {
        Booking first = book(spaceId, hours(0, 1));
        book(spaceId, hours(1, 2));

        Booking extended = new Booking(first.id(), userId, spaceId, hours(0, 2), BookingStatus.CONFIRMED, "motivo", null);

        assertThatThrownBy(() -> bookings.update(extended)).isInstanceOf(RuleViolationException.class);
    }

    @Test
    void laSerieSeCreaEntera() {
        List<Booking> series = bookings.createAllIfAvailable(List.of(
                Booking.newConfirmedInSeries(userId, spaceId, hours(0, 1), null, "serie-1"),
                Booking.newConfirmedInSeries(userId, spaceId, hours(24, 25), null, "serie-1")));

        assertThat(series).hasSize(2).allSatisfy(b -> assertThat(b.id()).isNotNull());
        assertThat(bookings.findConfirmedBySeries("serie-1")).hasSize(2);
    }

    @Test
    void siUnaOcurrenciaChocaNoSeCreaNinguna() {
        book(spaceId, hours(24, 25));

        assertThatThrownBy(() -> bookings.createAllIfAvailable(List.of(
                Booking.newConfirmedInSeries(userId, spaceId, hours(0, 1), null, "serie-2"),
                Booking.newConfirmedInSeries(userId, spaceId, hours(24, 25), null, "serie-2"))))
                .isInstanceOfSatisfying(RuleViolationException.class,
                        e -> assertThat(e.code()).isEqualTo("SLOT_UNAVAILABLE"));

        assertThat(bookings.findConfirmedBySeries("serie-2")).isEmpty();
        assertThat(bookings.findConfirmedBySpaceBetween(spaceId, T0.minusSeconds(3600), T0.plusSeconds(3 * 86400L)))
                .hasSize(1);
    }

    @Test
    void laSerieSoloDevuelveLasConfirmadas() {
        List<Booking> series = bookings.createAllIfAvailable(List.of(
                Booking.newConfirmedInSeries(userId, spaceId, hours(0, 1), null, "serie-3"),
                Booking.newConfirmedInSeries(userId, spaceId, hours(24, 25), null, "serie-3")));
        bookings.updateAll(List.of(series.get(1).cancel(T0.minusSeconds(3600))));

        assertThat(bookings.findConfirmedBySeries("serie-3")).extracting(Booking::id).containsExactly(series.get(0).id());
    }

    @Test
    void consultaPorEspacioYRangoUsaSemiabiertoYSoloConfirmadas() {
        Booking inside = book(spaceId, hours(1, 2));
        Booking cancelled = book(spaceId, hours(3, 4));
        bookings.update(cancelled.cancel(T0.minusSeconds(3600)));
        book(otherSpaceId, hours(1, 2));

        assertThat(bookings.findConfirmedBySpaceBetween(spaceId, T0, T0.plusSeconds(10 * 3600L)))
                .extracting(Booking::id).containsExactly(inside.id());
        // una reserva que termina exactamente al empezar el rango queda fuera
        assertThat(bookings.findConfirmedBySpaceBetween(spaceId, T0.plusSeconds(2 * 3600L), T0.plusSeconds(5 * 3600L)))
                .isEmpty();
    }

    @Test
    void consultaPorLugarIncluyeTodasSusSalas() {
        book(spaceId, hours(1, 2));
        book(otherSpaceId, hours(1, 2));

        assertThat(bookings.findConfirmedByLocationBetween(locationId, T0, T0.plusSeconds(5 * 3600L))).hasSize(2);
        assertThat(bookings.findConfirmedByLocationBetween(locationId + 99, T0, T0.plusSeconds(5 * 3600L))).isEmpty();
    }

    @Test
    void misReservasSoloSonLasMiasYFuturas() {
        Booking mine = book(spaceId, hours(5, 6));
        book(spaceId, hours(0, 1));
        bookings.createIfAvailable(Booking.newConfirmed(otherUserId, otherSpaceId, hours(5, 6), null));

        assertThat(bookings.findConfirmedByUser(userId, T0.plusSeconds(2 * 3600L)))
                .extracting(Booking::id).containsExactly(mine.id());
    }

    @Test
    void futurasPorEspacioYPorLugarYProximas() {
        book(spaceId, hours(0, 1));
        Booking future = book(spaceId, hours(5, 6));
        Booking futureOther = book(otherSpaceId, hours(5, 6));
        Instant from = T0.plusSeconds(2 * 3600L);

        assertThat(bookings.findFutureConfirmedBySpace(spaceId, from)).extracting(Booking::id)
                .containsExactly(future.id());
        assertThat(bookings.findFutureConfirmedByLocation(locationId, from)).extracting(Booking::id)
                .containsExactlyInAnyOrder(future.id(), futureOther.id());
        assertThat(bookings.findUpcoming(from)).extracting(Booking::id)
                .containsExactlyInAnyOrder(future.id(), futureOther.id());
    }

    @Test
    void unaReservaInexistenteNoSeEncuentra() {
        assertThat(bookings.findById(123456)).isEmpty();
    }
}
