package com.spabila.domain.notification.service;

import static org.junit.jupiter.api.Assertions.*;

import com.spabila.domain.booking.model.Booking;
import com.spabila.domain.location.model.Location;
import com.spabila.domain.notification.model.BookingDetail;
import com.spabila.domain.notification.model.CalendarInvite;
import com.spabila.domain.notification.model.NotificationType;
import com.spabila.domain.shared.vo.TimeInterval;
import com.spabila.domain.space.model.Space;
import com.spabila.domain.user.model.Role;
import com.spabila.domain.user.model.User;
import com.spabila.domain.user.model.UserStatus;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;

class NotificationFactoryTest {

    private static final Instant NOW = Instant.parse("2026-12-05T10:00:00Z");
    private final NotificationFactory factory = new NotificationFactory(Clock.fixed(NOW, ZoneOffset.UTC));

    private final User ana = new User(1L, "ana@a.es", "Ana", Role.USER, UserStatus.ACTIVE);
    private final User admin = new User(2L, "ad@a.es", "Admin", Role.ADMIN, UserStatus.ACTIVE);
    private final Location place = new Location(3L, "Templo nuevo", null, "Calle 1", ZoneId.of("Europe/Madrid"), true);
    private final Space room = new Space(4L, 3L, "Sala 1", null, 10, true, 15);

    private BookingDetail detail(long id, String start, String reason) {
        var interval = new TimeInterval(Instant.parse(start), Instant.parse(start).plusSeconds(3600));
        return new BookingDetail(new Booking(id, 1L, 4L, interval,
                com.spabila.domain.booking.model.BookingStatus.CONFIRMED, reason), room, place);
    }

    @Test
    void elAvisoDeRestablecimientoYDeBorradoVanAlUsuarioSinDatosExtra() {
        var reset = factory.passwordResetByAdmin(ana);
        var deleted = factory.accountDeleted(ana);

        assertEquals(NotificationType.PASSWORD_RESET_BY_ADMIN, reset.type());
        assertEquals(NotificationType.ACCOUNT_DELETED, deleted.type());
        assertEquals("ana@a.es", reset.recipientEmail());
        assertTrue(reset.data().isEmpty());
        assertNull(deleted.invite());
    }

    @Test
    void anAccountNoticeHasNoInvite() {
        var n = factory.accountRequested(ana);
        assertEquals(NotificationType.ACCOUNT_REQUESTED, n.type());
        assertEquals("ana@a.es", n.recipientEmail());
        assertFalse(n.hasInvite());
    }

    @Test
    void statusChangesMapToTheirNotice() {
        assertEquals(NotificationType.ACCOUNT_APPROVED,
                factory.accountStatusChanged(ana, UserStatus.PENDING).type());
        assertEquals(NotificationType.ACCOUNT_REACTIVATED,
                factory.accountStatusChanged(ana, UserStatus.BLOCKED).type());
        var rejected = new User(1L, "ana@a.es", "Ana", Role.USER, UserStatus.REJECTED);
        assertEquals(NotificationType.ACCOUNT_REJECTED, factory.accountStatusChanged(rejected, UserStatus.PENDING).type());
        var blocked = new User(1L, "ana@a.es", "Ana", Role.USER, UserStatus.BLOCKED);
        assertEquals(NotificationType.ACCOUNT_BLOCKED, factory.accountStatusChanged(blocked, UserStatus.ACTIVE).type());
    }

    @Test
    void theAdminNoticeNamesTheRequesterWithoutTheReason() {
        var n = factory.adminNewRequest(admin, ana);
        assertEquals("ad@a.es", n.recipientEmail());
        assertEquals("Ana", n.data().get("requesterName"));
        assertEquals("ana@a.es", n.data().get("requesterEmail"));
    }

    @Test
    void aNewBookingCarriesARequestWithAStableUid() {
        var n = factory.bookingsCreated(ana, List.of(detail(9, "2026-12-10T09:00:00Z", "Ensayo")));
        assertEquals(NotificationType.BOOKING_CREATED, n.type());
        assertEquals(CalendarInvite.Method.REQUEST, n.invite().method());
        var event = n.invite().events().get(0);
        assertEquals("booking-9@spabila", event.uid());
        assertEquals("Sala 1 · Templo nuevo", event.summary());
        assertEquals("Sala 1, Templo nuevo (Calle 1)", event.location());
        assertEquals("Ensayo", event.description());
        assertEquals("Europe/Madrid", n.data().get("timezone"));
    }

    @Test
    void aSeriesIsOneNoticeWithOneEventPerBooking() {
        var n = factory.bookingsCreated(ana, List.of(
                detail(1, "2026-12-10T09:00:00Z", null), detail(2, "2026-12-17T09:00:00Z", null),
                detail(3, "2026-12-24T09:00:00Z", null)));
        assertEquals(NotificationType.BOOKING_SERIES_CREATED, n.type());
        assertEquals(3, n.invite().events().size());
        assertEquals("3", n.data().get("count"));
        assertEquals("", n.invite().events().get(0).description());
    }

    @Test
    void cancellingSeveralIsOneNoticeWithOneCancelEach() {
        var n = factory.bookingsCancelled(ana, List.of(
                detail(1, "2026-12-10T09:00:00Z", "secreto"), detail(2, "2026-12-17T09:00:00Z", "secreto")), ana);
        assertEquals(NotificationType.BOOKING_CANCELLED, n.type());
        assertEquals(CalendarInvite.Method.CANCEL, n.invite().method());
        assertEquals(2, n.invite().events().size());
        assertEquals("", n.invite().events().get(0).description(), "una cancelación no repite el motivo");
        assertNull(n.data().get("actorName"));
    }

    @Test
    void anAdminActionNamesTheAdmin() {
        var n = factory.bookingsCancelled(ana, List.of(detail(1, "2026-12-10T09:00:00Z", null)), admin);
        assertEquals("Admin", n.data().get("actorName"));
    }

    @Test
    void theSequenceGrowsWithTimeAndKeepsTheUid() {
        var later = new NotificationFactory(Clock.fixed(NOW.plusSeconds(60), ZoneOffset.UTC));
        var d = List.of(detail(9, "2026-12-10T09:00:00Z", null));
        var first = factory.bookingsCreated(ana, d).invite().events().get(0);
        var cancel = later.bookingsCancelled(ana, d, ana).invite().events().get(0);
        assertEquals(first.uid(), cancel.uid());
        assertTrue(cancel.sequence() > first.sequence());
    }

    @Test
    void noticesNeedBookings() {
        assertThrows(IllegalArgumentException.class, () -> factory.bookingsCreated(ana, List.of()));
    }
}
