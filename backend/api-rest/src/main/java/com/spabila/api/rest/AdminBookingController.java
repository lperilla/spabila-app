package com.spabila.api.rest;

import com.spabila.domain.booking.model.BookingSummary;
import com.spabila.domain.booking.port.in.ListUpcomingBookingsUseCase;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/admin/bookings")
class AdminBookingController {

    record BookingDto(long id, String userEmail, String userName, String spaceName, String locationName,
                      Instant start, Instant end, String reason) {

        static BookingDto from(BookingSummary b) {
            return new BookingDto(b.id(), b.userEmail(), b.userName(), b.spaceName(), b.locationName(),
                    b.interval().start(), b.interval().end(), b.reason());
        }
    }

    private final ListUpcomingBookingsUseCase listUpcomingBookings;

    AdminBookingController(ListUpcomingBookingsUseCase listUpcomingBookings) {
        this.listUpcomingBookings = listUpcomingBookings;
    }

    @GetMapping
    List<BookingDto> list() {
        return listUpcomingBookings.execute().stream().map(BookingDto::from).toList();
    }
}
