package com.spabila.api.rest;

import com.spabila.domain.booking.command.SearchBookingsQuery;
import com.spabila.domain.booking.model.BookingSearchCriteria;
import com.spabila.domain.booking.model.BookingStatusFilter;
import com.spabila.domain.booking.model.BookingSummary;
import com.spabila.domain.booking.port.in.ListUpcomingBookingsUseCase;
import com.spabila.domain.booking.port.in.SearchBookingsUseCase;
import com.spabila.domain.shared.vo.PageResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.Set;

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

    record BookingsPageDto(List<BookingDto> items, int page, int size, long total) {

        static BookingsPageDto from(PageResult<BookingSummary> result) {
            return new BookingsPageDto(result.items().stream().map(BookingDto::from).toList(),
                    result.page(), result.size(), result.total());
        }
    }

    private final ListUpcomingBookingsUseCase listUpcomingBookings;
    private final SearchBookingsUseCase searchBookings;

    AdminBookingController(ListUpcomingBookingsUseCase listUpcomingBookings, SearchBookingsUseCase searchBookings) {
        this.listUpcomingBookings = listUpcomingBookings;
        this.searchBookings = searchBookings;
    }

    /**
     * Búsqueda paginada de las reservas de cualquier persona. {@code status}: UPCOMING (por defecto), PAST,
     * CANCELLED o ALL. {@code from}/{@code to} acotan el inicio. {@code dir}: asc (por defecto) o desc.
     */
    @GetMapping("/search")
    BookingsPageDto search(@RequestParam(required = false) Set<Long> spaceId,
                           @RequestParam(required = false) Long locationId,
                           @RequestParam(required = false) Instant from,
                           @RequestParam(required = false) Instant to,
                           @RequestParam(required = false) BookingStatusFilter status,
                           @RequestParam(required = false) Boolean recurring,
                           @RequestParam(required = false) String q,
                           @RequestParam(defaultValue = "asc") String dir,
                           @RequestParam(defaultValue = "0") int page,
                           @RequestParam(defaultValue = "10") int size) {
        var criteria = new BookingSearchCriteria(spaceId, from, to, status, recurring, q,
                "desc".equalsIgnoreCase(dir), page, size);
        return BookingsPageDto.from(searchBookings.execute(new SearchBookingsQuery(locationId, criteria)));
    }

    @GetMapping
    List<BookingDto> list() {
        return listUpcomingBookings.execute().stream().map(BookingDto::from).toList();
    }
}
