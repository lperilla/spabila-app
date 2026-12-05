package com.spabila.api.rest;

import com.spabila.api.rest.security.AppPrincipal;
import com.spabila.domain.booking.command.CancelBookingCommand;
import com.spabila.domain.booking.command.CancelBookingSeriesCommand;
import com.spabila.domain.booking.command.CreateRecurringBookingCommand;
import com.spabila.domain.booking.command.CreateBookingCommand;
import com.spabila.domain.booking.command.ExtendBookingCommand;
import com.spabila.domain.booking.command.FinishBookingCommand;
import com.spabila.domain.booking.command.SearchMyBookingsQuery;
import com.spabila.domain.booking.command.UpdateBookingCommand;
import com.spabila.domain.booking.command.ListCalendarQuery;
import com.spabila.domain.booking.command.ListSpaceAgendaQuery;
import com.spabila.domain.booking.model.BookingSearchCriteria;
import com.spabila.domain.booking.model.BookingStatusFilter;
import com.spabila.domain.booking.model.CalendarEntry;
import com.spabila.domain.booking.model.MyBooking;
import com.spabila.domain.booking.model.RecurrencePattern;
import com.spabila.domain.booking.port.in.CancelBookingSeriesUseCase;
import com.spabila.domain.booking.port.in.CancelBookingUseCase;
import com.spabila.domain.booking.port.in.CreateRecurringBookingUseCase;
import com.spabila.domain.booking.port.in.ExtendBookingUseCase;
import com.spabila.domain.booking.port.in.FinishBookingUseCase;
import com.spabila.domain.booking.port.in.SearchMyBookingsUseCase;
import com.spabila.domain.booking.port.in.UpdateBookingUseCase;
import com.spabila.domain.shared.vo.PageResult;
import com.spabila.domain.booking.port.in.ListCalendarUseCase;
import com.spabila.domain.booking.port.in.ListMyBookingsUseCase;
import com.spabila.domain.booking.port.in.ListSpaceAgendaUseCase;
import com.spabila.domain.booking.model.Booking;
import com.spabila.domain.booking.port.in.CreateBookingUseCase;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/bookings")
class BookingController {

    record CreateBookingRequest(@NotNull Long spaceId, @NotNull Instant start, @NotNull Instant end,
                                @Size(max = 255) String reason) {
    }

    /**
     * Serie de reservas (start/end son la primera). Patrón: cada {@code intervalWeeks} semanas (1 por defecto), en los
     * {@code daysOfWeek} (el día de la primera si se omiten), hasta {@code occurrences} reservas o hasta la fecha
     * {@code until}: uno de los dos. Compatible con la petición antigua (solo {@code occurrences}).
     */
    record CreateRecurringBookingRequest(@NotNull Long spaceId, @NotNull Instant start, @NotNull Instant end,
                                         @Size(max = 255) String reason, @Min(2) @Max(52) Integer occurrences,
                                         @Min(1) @Max(52) Integer intervalWeeks, @Size(max = 7) Set<DayOfWeek> daysOfWeek,
                                         LocalDate until) {

        RecurrencePattern pattern() {
            return new RecurrencePattern(intervalWeeks == null ? 1 : intervalWeeks, daysOfWeek, occurrences, until);
        }
    }

    record BookingResponse(long id, long spaceId, Instant start, Instant end, String status, String reason,
                           boolean recurring) {

        static BookingResponse from(Booking b) {
            return new BookingResponse(b.id(), b.spaceId(), b.interval().start(), b.interval().end(),
                    b.status().name(), b.reason(), b.recurring());
        }
    }

    record UpdateBookingRequest(@NotNull Long spaceId, @NotNull Instant start, @NotNull Instant end,
                                @Size(max = 255) String reason) {
    }

    record ExtendRequest(@NotNull Instant end) {
    }

    record MyBookingResponse(long id, long spaceId, String spaceName, String locationName, String timezone,
                             Instant start, Instant end, String reason, boolean recurring,
                             long locationId, String status) {

        static MyBookingResponse from(MyBooking b) {
            return new MyBookingResponse(b.id(), b.spaceId(), b.spaceName(), b.locationName(),
                    b.timezone().getId(), b.interval().start(), b.interval().end(), b.reason(), b.recurring(),
                    b.locationId(), b.status().name());
        }
    }

    record MyBookingsPageResponse(List<MyBookingResponse> items, int page, int size, long total) {

        static MyBookingsPageResponse from(PageResult<MyBooking> result) {
            return new MyBookingsPageResponse(result.items().stream().map(MyBookingResponse::from).toList(),
                    result.page(), result.size(), result.total());
        }
    }

    record BusySlot(Instant start, Instant end) {
    }

    record CalendarEntryResponse(Long id, long spaceId, Instant start, Instant end, boolean manageable,
                                 String bookedBy, String reason, boolean recurring) {

        static CalendarEntryResponse from(CalendarEntry e) {
            return new CalendarEntryResponse(e.bookingId(), e.spaceId(), e.interval().start(), e.interval().end(),
                    e.manageable(), e.bookedBy(), e.reason(), e.recurring());
        }
    }

    private final CreateBookingUseCase createBooking;
    private final CreateRecurringBookingUseCase createRecurringBooking;
    private final CancelBookingSeriesUseCase cancelBookingSeries;
    private final UpdateBookingUseCase updateBooking;
    private final CancelBookingUseCase cancelBooking;
    private final FinishBookingUseCase finishBooking;
    private final ExtendBookingUseCase extendBooking;
    private final ListMyBookingsUseCase listMyBookings;
    private final SearchMyBookingsUseCase searchMyBookings;
    private final ListSpaceAgendaUseCase listSpaceAgenda;
    private final ListCalendarUseCase listCalendar;

    BookingController(CreateBookingUseCase createBooking, CreateRecurringBookingUseCase createRecurringBooking,
                      CancelBookingSeriesUseCase cancelBookingSeries, UpdateBookingUseCase updateBooking,
                      CancelBookingUseCase cancelBooking,
                      FinishBookingUseCase finishBooking, ExtendBookingUseCase extendBooking,
                      ListMyBookingsUseCase listMyBookings, SearchMyBookingsUseCase searchMyBookings,
                      ListSpaceAgendaUseCase listSpaceAgenda,
                      ListCalendarUseCase listCalendar) {
        this.createBooking = createBooking;
        this.createRecurringBooking = createRecurringBooking;
        this.cancelBookingSeries = cancelBookingSeries;
        this.updateBooking = updateBooking;
        this.cancelBooking = cancelBooking;
        this.finishBooking = finishBooking;
        this.extendBooking = extendBooking;
        this.listMyBookings = listMyBookings;
        this.searchMyBookings = searchMyBookings;
        this.listSpaceAgenda = listSpaceAgenda;
        this.listCalendar = listCalendar;
    }

    @GetMapping("/mine")
    List<MyBookingResponse> mine(@AuthenticationPrincipal AppPrincipal user) {
        return listMyBookings.execute(user.id()).stream().map(MyBookingResponse::from).toList();
    }

    /**
     * Búsqueda paginada de las reservas propias, con histórico. {@code status}: UPCOMING (por defecto), PAST,
     * CANCELLED o ALL. {@code from}/{@code to} acotan el inicio. {@code dir}: asc (por defecto) o desc.
     */
    @GetMapping("/mine/search")
    MyBookingsPageResponse searchMine(@AuthenticationPrincipal AppPrincipal user,
                                      @RequestParam(required = false) Set<Long> spaceId,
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
        return MyBookingsPageResponse.from(
                searchMyBookings.execute(new SearchMyBookingsQuery(user.id(), locationId, criteria)));
    }

    /** Tramos ocupados de un espacio en un rango, para pintar la agenda del día. */
    @GetMapping("/agenda")
    List<BusySlot> agenda(@RequestParam long spaceId, @RequestParam Instant from, @RequestParam Instant to) {
        return listSpaceAgenda.execute(new ListSpaceAgendaQuery(spaceId, from, to)).stream()
                .map(i -> new BusySlot(i.start(), i.end())).toList();
    }

    /** Calendario de un lugar (o de una de sus salas) en un rango; las reservas ajenas solo muestran el tramo. */
    @GetMapping("/calendar")
    List<CalendarEntryResponse> calendar(@AuthenticationPrincipal AppPrincipal user, @RequestParam long locationId,
                                         @RequestParam(required = false) Long spaceId,
                                         @RequestParam Instant from, @RequestParam Instant to) {
        return listCalendar.execute(new ListCalendarQuery(user.id(), locationId, spaceId, from, to)).stream()
                .map(CalendarEntryResponse::from).toList();
    }

    /** Mueve una reserva futura a otra sala, día u hora. Si es de una serie, solo cambia esta ocurrencia. */
    @PutMapping("/{id}")
    BookingResponse update(@AuthenticationPrincipal AppPrincipal user, @PathVariable long id,
                           @Valid @RequestBody UpdateBookingRequest request) {
        return BookingResponse.from(updateBooking.execute(new UpdateBookingCommand(user.id(), id,
                request.spaceId(), request.start(), request.end(), request.reason())));
    }

    @PostMapping("/{id}/cancel")
    BookingResponse cancel(@AuthenticationPrincipal AppPrincipal user, @PathVariable long id) {
        return BookingResponse.from(cancelBooking.execute(new CancelBookingCommand(user.id(), id)));
    }

    /** Cancela esta reserva y las siguientes de su serie. */
    @PostMapping("/{id}/cancel-series")
    List<BookingResponse> cancelSeries(@AuthenticationPrincipal AppPrincipal user, @PathVariable long id) {
        return cancelBookingSeries.execute(new CancelBookingSeriesCommand(user.id(), id)).stream()
                .map(BookingResponse::from).toList();
    }

    @PostMapping("/{id}/finish")
    BookingResponse finish(@AuthenticationPrincipal AppPrincipal user, @PathVariable long id) {
        return BookingResponse.from(finishBooking.execute(new FinishBookingCommand(user.id(), id)));
    }

    @PostMapping("/{id}/extend")
    BookingResponse extend(@AuthenticationPrincipal AppPrincipal user, @PathVariable long id,
                           @Valid @RequestBody ExtendRequest request) {
        return BookingResponse.from(extendBooking.execute(new ExtendBookingCommand(user.id(), id, request.end())));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    BookingResponse create(@AuthenticationPrincipal AppPrincipal user,
                           @Valid @RequestBody CreateBookingRequest request) {
        return BookingResponse.from(createBooking.execute(new CreateBookingCommand(
                user.id(), request.spaceId(), request.start(), request.end(), request.reason())));
    }

    @PostMapping("/recurring")
    @ResponseStatus(HttpStatus.CREATED)
    List<BookingResponse> createRecurring(@AuthenticationPrincipal AppPrincipal user,
                                          @Valid @RequestBody CreateRecurringBookingRequest request) {
        return createRecurringBooking.execute(new CreateRecurringBookingCommand(user.id(), request.spaceId(),
                request.start(), request.end(), request.reason(), request.pattern())).stream()
                .map(BookingResponse::from).toList();
    }
}
