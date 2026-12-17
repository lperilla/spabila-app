package com.spabila.persistence.postgres;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.spabila.domain.booking.model.Booking;
import com.spabila.domain.booking.model.BookingSearchCriteria;
import com.spabila.domain.booking.model.BookingStatus;
import com.spabila.domain.booking.model.BookingStatusFilter;
import com.spabila.domain.shared.error.RuleViolationException;
import com.spabila.domain.shared.vo.TimeInterval;
import java.time.Instant;
import java.util.List;
import java.util.Set;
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
    void colorYEmojiHacenIdaYVueltaYSobrevivenAEditarOtrosCampos() {
        String family = "👨‍👩‍👧";
        Booking created = bookings.createIfAvailable(
                Booking.newConfirmed(userId, spaceId, hours(0, 1), "coro", "emerald", family));

        Booking read = bookings.findById(created.id()).orElseThrow();
        assertThat(read.color()).isEqualTo("emerald");
        assertThat(read.emoji()).isEqualTo(family);

        Booking moved = bookings.update(read.reschedule(spaceId, hours(2, 3), "otro motivo", Instant.EPOCH));
        assertThat(bookings.findById(moved.id()).orElseThrow().color()).isEqualTo("emerald");
        assertThat(bookings.findById(moved.id()).orElseThrow().emoji()).isEqualTo(family);

        Booking cleared = bookings.update(moved.reschedule(spaceId, hours(2, 3), "otro motivo", null, null, Instant.EPOCH));
        assertThat(bookings.findById(cleared.id()).orElseThrow().color()).isNull();
        assertThat(bookings.findById(cleared.id()).orElseThrow().emoji()).isNull();
    }

    @Test
    void unaReservaSinPersonalizarSeGuardaConColorYEmojiNulos() {
        Booking plain = book(spaceId, hours(0, 1));
        Booking read = bookings.findById(plain.id()).orElseThrow();
        assertThat(read.color()).isNull();
        assertThat(read.emoji()).isNull();
    }

    @Test
    void borrarLasReservasDeUnUsuarioNoTocaLasDeOtrosYPermiteBorrarlo() {
        Booking mine = book(spaceId, hours(0, 1));
        Booking series = bookings.createIfAvailable(Booking.newConfirmed(userId, spaceId, hours(5, 6), "otra"));
        Booking theirs = bookings.createIfAvailable(Booking.newConfirmed(otherUserId, spaceId, hours(2, 3), "suya"));

        bookings.deleteByUser(userId);
        users.delete(userId);

        assertThat(bookings.findById(mine.id())).isEmpty();
        assertThat(bookings.findById(series.id())).isEmpty();
        assertThat(bookings.findById(theirs.id())).contains(theirs);
        assertThat(users.findById(userId)).isEmpty();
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

    private static final Instant NOW = T0.plusSeconds(10 * 3600L);

    private BookingSearchCriteria search(BookingStatusFilter status, Set<Long> spaces, Instant from, Instant to,
                                         Boolean recurring, String text, boolean newestFirst, int page, int size) {
        return new BookingSearchCriteria(spaces, from, to, status, recurring, text, newestFirst, page, size);
    }

    private BookingSearchCriteria search(BookingStatusFilter status) {
        return search(status, Set.of(), null, null, null, null, false, 0, 50);
    }

    @Test
    void lasSalasSalenDeTodasLasReservasPropiasQueCumplenLosFiltrosYNoDeLasAjenas() {
        book(spaceId, hours(0, 1)); // pasada
        book(spaceId, hours(20, 21)); // próxima
        bookings.createIfAvailable(Booking.newConfirmed(otherUserId, otherSpaceId, hours(20, 21), "ajena"));

        assertThat(bookings.findSpaceIds(userId, search(BookingStatusFilter.UPCOMING), NOW)).containsExactly(spaceId);
        assertThat(bookings.findSpaceIds(userId, search(BookingStatusFilter.CANCELLED), NOW)).isEmpty();
        assertThat(bookings.findSpaceIds(otherUserId, search(BookingStatusFilter.ALL), NOW))
                .containsExactly(otherSpaceId);
        // El filtro de sala no limita las opciones: se calculan con el resto de filtros.
        assertThat(bookings.findSpaceIds(userId,
                search(BookingStatusFilter.ALL, Set.of(otherSpaceId), null, null, null, null, false, 0, 50), NOW))
                .containsExactly(spaceId);
    }

    @Test
    void busquedaSeparaProximasPasadasYCanceladasSoloDelUsuario() {
        Booking past = book(spaceId, hours(0, 1));
        Booking inProgress = book(spaceId, hours(9, 11));
        Booking upcoming = book(spaceId, hours(20, 21));
        Booking cancelled = book(spaceId, hours(30, 31));
        bookings.update(cancelled.cancel(T0));
        bookings.createIfAvailable(Booking.newConfirmed(otherUserId, otherSpaceId, hours(20, 21), "ajena"));

        assertThat(bookings.search(userId, search(BookingStatusFilter.UPCOMING), NOW).items())
                .extracting(Booking::id).containsExactly(inProgress.id(), upcoming.id());
        assertThat(bookings.search(userId, search(BookingStatusFilter.PAST), NOW).items())
                .extracting(Booking::id).containsExactly(past.id());
        assertThat(bookings.search(userId, search(BookingStatusFilter.CANCELLED), NOW).items())
                .extracting(Booking::id).containsExactly(cancelled.id());
        assertThat(bookings.search(userId, search(BookingStatusFilter.ALL), NOW).total()).isEqualTo(4);
    }

    @Test
    void busquedaFiltraPorSalaRangoDeInicioSerieYTexto() {
        Booking a = bookings.createIfAvailable(Booking.newConfirmed(userId, spaceId, hours(20, 21), "Ensayo del coro"));
        Booking b = bookings.createIfAvailable(
                Booking.newConfirmedInSeries(userId, otherSpaceId, hours(22, 23), "Yoga 100% zen", "s-1"));
        Booking c = bookings.createIfAvailable(Booking.newConfirmed(userId, spaceId, hours(24, 25), null));
        var all = BookingStatusFilter.ALL;

        assertThat(ids(search(all, Set.of(otherSpaceId), null, null, null, null, false, 0, 50)))
                .containsExactly(b.id());
        assertThat(ids(search(all, Set.of(), T0.plusSeconds(22 * 3600L), T0.plusSeconds(24 * 3600L), null, null,
                false, 0, 50))).containsExactly(b.id());
        assertThat(ids(search(all, Set.of(), null, null, true, null, false, 0, 50))).containsExactly(b.id());
        assertThat(ids(search(all, Set.of(), null, null, false, null, false, 0, 50)))
                .containsExactly(a.id(), c.id());
        assertThat(ids(search(all, Set.of(), null, null, null, "CORO", false, 0, 50))).containsExactly(a.id());
        // % y _ se buscan literalmente, no como comodines
        assertThat(ids(search(all, Set.of(), null, null, null, "100%", false, 0, 50))).containsExactly(b.id());
        assertThat(ids(search(all, Set.of(), null, null, null, "%", false, 0, 50))).containsExactly(b.id());
        assertThat(ids(search(all, Set.of(), null, null, null, "_", false, 0, 50))).isEmpty();
    }

    @Test
    void busquedaOrdenaYPaginaConElTotalCompleto() {
        Booking first = book(spaceId, hours(20, 21));
        Booking second = book(spaceId, hours(22, 23));
        Booking third = book(spaceId, hours(24, 25));
        var all = BookingStatusFilter.ALL;

        var page0 = bookings.search(userId, search(all, Set.of(), null, null, null, null, false, 0, 2), NOW);
        var page1 = bookings.search(userId, search(all, Set.of(), null, null, null, null, false, 1, 2), NOW);
        var newest = bookings.search(userId, search(all, Set.of(), null, null, null, null, true, 0, 2), NOW);

        assertThat(page0.items()).extracting(Booking::id).containsExactly(first.id(), second.id());
        assertThat(page1.items()).extracting(Booking::id).containsExactly(third.id());
        assertThat(page0.total()).isEqualTo(3);
        assertThat(page1.total()).isEqualTo(3);
        assertThat(newest.items()).extracting(Booking::id).containsExactly(third.id(), second.id());
    }

    private List<Long> ids(BookingSearchCriteria criteria) {
        return bookings.search(userId, criteria, NOW).items().stream().map(Booking::id).toList();
    }
}
