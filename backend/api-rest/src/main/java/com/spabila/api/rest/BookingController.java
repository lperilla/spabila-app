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
import com.spabila.domain.booking.command.UpdateBookingSeriesCommand;
import com.spabila.domain.booking.command.UpdateBookingSeriesStyleCommand;
import com.spabila.domain.booking.model.ConflictPolicy;
import com.spabila.domain.booking.model.EditScope;
import com.spabila.domain.booking.model.SeriesPreview;
import com.spabila.domain.booking.command.GetBookingSeriesPatternQuery;
import com.spabila.domain.booking.port.in.GetBookingSeriesPatternUseCase;
import com.spabila.domain.booking.port.in.PreviewBookingSeriesUpdateUseCase;
import com.spabila.domain.booking.port.in.PreviewRecurringBookingUseCase;
import com.spabila.domain.booking.port.in.UpdateBookingSeriesUseCase;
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
import com.spabila.domain.booking.port.in.ListMyBookingSpacesUseCase;
import com.spabila.domain.booking.port.in.SearchMyBookingsUseCase;
import com.spabila.domain.booking.port.in.UpdateBookingSeriesStyleUseCase;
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
                                @Size(max = 255) String reason, @Size(max = 16) String color,
                                @Size(max = 32) String emoji) {
    }

    /**
     * Serie de reservas (start/end son la primera). Patrón: cada {@code intervalWeeks} semanas (1 por defecto), en los
     * {@code daysOfWeek} (el día de la primera si se omiten), hasta {@code occurrences} reservas o hasta la fecha
     * {@code until}: uno de los dos. Compatible con la petición antigua (solo {@code occurrences}).
     */
    record CreateRecurringBookingRequest(@NotNull Long spaceId, @NotNull Instant start, @NotNull Instant end,
                                         @Size(max = 255) String reason, @Min(2) @Max(52) Integer occurrences,
                                         @Min(1) @Max(52) Integer intervalWeeks, @Size(max = 7) Set<DayOfWeek> daysOfWeek,
                                         LocalDate until, @Size(max = 16) String color, @Size(max = 32) String emoji,
                                         ConflictPolicy conflictPolicy) {

        RecurrencePattern pattern() {
            return new RecurrencePattern(intervalWeeks == null ? 1 : intervalWeeks, daysOfWeek, occurrences, until);
        }
    }

    record BookingResponse(long id, long spaceId, Instant start, Instant end, String status, String reason,
                           boolean recurring, String color, String emoji) {

        static BookingResponse from(Booking b) {
            return new BookingResponse(b.id(), b.spaceId(), b.interval().start(), b.interval().end(),
                    b.status().name(), b.reason(), b.recurring(), b.color(), b.emoji());
        }
    }

    /** {@code color} y {@code emoji} sustituyen a los actuales: ausentes o null los quitan (reenviar los vigentes). */
    record UpdateBookingRequest(@NotNull Long spaceId, @NotNull Instant start, @NotNull Instant end,
                                @Size(max = 255) String reason, @Size(max = 16) String color,
                                @Size(max = 32) String emoji) {
    }

    /** Como {@link UpdateBookingRequest}, con el alcance obligatorio: nunca se asume uno por omisión. */
    record UpdateBookingSeriesRequest(@NotNull EditScope scope, @NotNull Long spaceId, @NotNull Instant start,
                                      @NotNull Instant end, @Size(max = 255) String reason,
                                      @Size(max = 16) String color, @Size(max = 32) String emoji,
                                      @Valid NewPattern pattern, ConflictPolicy conflictPolicy) {

        UpdateBookingSeriesCommand toCommand(long actorId, long bookingId) {
            return new UpdateBookingSeriesCommand(actorId, bookingId, scope, spaceId, start, end, reason, color, emoji,
                    pattern == null ? null : pattern.toDomain(), conflictPolicy);
        }
    }

    /** Patrón nuevo de la serie (solo con THIS_AND_FOLLOWING): las mismas reglas que al crearla. */
    record NewPattern(@Min(1) @Max(52) Integer intervalWeeks, @Size(max = 7) Set<DayOfWeek> daysOfWeek,
                      @Min(2) @Max(52) Integer occurrences, LocalDate until) {

        RecurrencePattern toDomain() {
            return new RecurrencePattern(intervalWeeks == null ? 1 : intervalWeeks, daysOfWeek, occurrences, until);
        }
    }

    /** Patrón deducido de la serie; {@code pattern} es null si no se puede deducir. */
    record SeriesPatternResponse(NewPatternView pattern) {
    }

    record NewPatternView(int intervalWeeks, Set<DayOfWeek> daysOfWeek, LocalDate until) {
    }

    record PreviewItemResponse(Long bookingId, Instant start, Instant end, String state, String code,
                               boolean skippable) {
    }

    record SeriesPreviewResponse(List<PreviewItemResponse> items, boolean hasConflicts, boolean hasBlockingConflicts) {

        static SeriesPreviewResponse from(SeriesPreview p) {
            return new SeriesPreviewResponse(p.items().stream()
                    .map(i -> new PreviewItemResponse(i.bookingId(), i.interval().start(), i.interval().end(),
                            i.state().name(), i.code(), i.skippable())).toList(),
                    p.hasConflicts(), p.hasBlockingConflicts());
        }
    }

    /** Motivo, color y emoji sustituyen a los de las siguientes reservas: ausentes o null los quitan. */
    record SeriesStyleRequest(@Size(max = 255) String reason, @Size(max = 16) String color,
                              @Size(max = 32) String emoji) {
    }

    record ExtendRequest(@NotNull Instant end) {
    }

    record MyBookingResponse(long id, long spaceId, String spaceName, String locationName, String timezone,
                             Instant start, Instant end, String reason, boolean recurring,
                             long locationId, String status, String color, String emoji) {

        static MyBookingResponse from(MyBooking b) {
            return new MyBookingResponse(b.id(), b.spaceId(), b.spaceName(), b.locationName(),
                    b.timezone().getId(), b.interval().start(), b.interval().end(), b.reason(), b.recurring(),
                    b.locationId(), b.status().name(), b.color(), b.emoji());
        }
    }

    record MyBookingsPageResponse(List<MyBookingResponse> items, int page, int size, long total) {

        static MyBookingsPageResponse from(PageResult<MyBooking> result) {
            return new MyBookingsPageResponse(result.items().stream().map(MyBookingResponse::from).toList(),
                    result.page(), result.size(), result.total());
        }
    }

    record MyBookingSpaceResponse(long spaceId, String spaceName, long locationId, String locationName) {
    }

    record BusySlot(Instant start, Instant end) {
    }

    record CalendarEntryResponse(Long id, long spaceId, Instant start, Instant end, boolean manageable,
                                 String bookedBy, String reason, boolean recurring, String color,
                                 String emoji) {

        static CalendarEntryResponse from(CalendarEntry e) {
            return new CalendarEntryResponse(e.bookingId(), e.spaceId(), e.interval().start(), e.interval().end(),
                    e.manageable(), e.bookedBy(), e.reason(), e.recurring(), e.color(), e.emoji());
        }
    }

    private final CreateBookingUseCase createBooking;
    private final CreateRecurringBookingUseCase createRecurringBooking;
    private final CancelBookingSeriesUseCase cancelBookingSeries;
    private final UpdateBookingUseCase updateBooking;
    private final UpdateBookingSeriesStyleUseCase updateBookingSeriesStyle;
    private final UpdateBookingSeriesUseCase updateBookingSeries;
    private final GetBookingSeriesPatternUseCase getBookingSeriesPattern;
    private final PreviewBookingSeriesUpdateUseCase previewBookingSeriesUpdate;
    private final PreviewRecurringBookingUseCase previewRecurringBooking;
    private final CancelBookingUseCase cancelBooking;
    private final FinishBookingUseCase finishBooking;
    private final ExtendBookingUseCase extendBooking;
    private final ListMyBookingsUseCase listMyBookings;
    private final SearchMyBookingsUseCase searchMyBookings;
    private final ListMyBookingSpacesUseCase listMyBookingSpaces;
    private final ListSpaceAgendaUseCase listSpaceAgenda;
    private final ListCalendarUseCase listCalendar;

    BookingController(CreateBookingUseCase createBooking, CreateRecurringBookingUseCase createRecurringBooking,
                      CancelBookingSeriesUseCase cancelBookingSeries, UpdateBookingUseCase updateBooking,
                      UpdateBookingSeriesStyleUseCase updateBookingSeriesStyle,
                      UpdateBookingSeriesUseCase updateBookingSeries,
                      GetBookingSeriesPatternUseCase getBookingSeriesPattern,
                      PreviewBookingSeriesUpdateUseCase previewBookingSeriesUpdate,
                      PreviewRecurringBookingUseCase previewRecurringBooking,
                      CancelBookingUseCase cancelBooking,
                      FinishBookingUseCase finishBooking, ExtendBookingUseCase extendBooking,
                      ListMyBookingsUseCase listMyBookings, SearchMyBookingsUseCase searchMyBookings,
                      ListMyBookingSpacesUseCase listMyBookingSpaces,
                      ListSpaceAgendaUseCase listSpaceAgenda,
                      ListCalendarUseCase listCalendar) {
        this.createBooking = createBooking;
        this.createRecurringBooking = createRecurringBooking;
        this.cancelBookingSeries = cancelBookingSeries;
        this.updateBooking = updateBooking;
        this.updateBookingSeriesStyle = updateBookingSeriesStyle;
        this.updateBookingSeries = updateBookingSeries;
        this.getBookingSeriesPattern = getBookingSeriesPattern;
        this.previewBookingSeriesUpdate = previewBookingSeriesUpdate;
        this.previewRecurringBooking = previewRecurringBooking;
        this.cancelBooking = cancelBooking;
        this.finishBooking = finishBooking;
        this.extendBooking = extendBooking;
        this.listMyBookings = listMyBookings;
        this.searchMyBookings = searchMyBookings;
        this.listMyBookingSpaces = listMyBookingSpaces;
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

    /**
     * Salas con reservas propias que cumplen los filtros (los mismos que {@code /mine/search}, salvo sala, orden y
     * página): alimenta el selector de sala de «Reservas» sin cargar todas las reservas.
     */
    @GetMapping("/mine/spaces")
    List<MyBookingSpaceResponse> mineSpaces(@AuthenticationPrincipal AppPrincipal user,
                                            @RequestParam(required = false) Instant from,
                                            @RequestParam(required = false) Instant to,
                                            @RequestParam(required = false) BookingStatusFilter status,
                                            @RequestParam(required = false) Boolean recurring,
                                            @RequestParam(required = false) String q) {
        var criteria = new BookingSearchCriteria(null, from, to, status, recurring, q, false, 0, 1);
        return listMyBookingSpaces.execute(new SearchMyBookingsQuery(user.id(), null, criteria)).stream()
                .map(s -> new MyBookingSpaceResponse(s.spaceId(), s.spaceName(), s.locationId(), s.locationName()))
                .toList();
    }

    /** Tramos ocupados de un espacio en un rango, para pintar la agenda del día. */
    @GetMapping("/agenda")
    List<BusySlot> agenda(@RequestParam long spaceId, @RequestParam Instant from, @RequestParam Instant to) {
        return listSpaceAgenda.execute(new ListSpaceAgendaQuery(spaceId, from, to)).stream()
                .map(i -> new BusySlot(i.start(), i.end())).toList();
    }

    /**
     * Calendario de un lugar (o de una de sus salas) en un rango. Todos ven tramo, nombre, motivo, color y emoji; el
     * correo nunca se expone y el id solo lo ve quien puede gestionar la reserva.
     */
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
                request.spaceId(), request.start(), request.end(), request.reason(), request.color(), request.emoji())));
    }

    /**
     * Modifica la reserva y, según {@code scope} (THIS_OCCURRENCE, THIS_AND_FOLLOWING o ENTIRE_SERIES), las de su serie.
     * Todo o nada: ante un conflicto responde 409 SERIES_UPDATE_CONFLICT con las ocurrencias afectadas.
     */
    @PutMapping("/{id}/series")
    List<BookingResponse> updateSeries(@AuthenticationPrincipal AppPrincipal user, @PathVariable long id,
                                       @Valid @RequestBody UpdateBookingSeriesRequest request) {
        return updateBookingSeries.execute(request.toCommand(user.id(), id)).stream().map(BookingResponse::from).toList();
    }

    /** Patrón de la serie de esta reserva (y las siguientes), deducido de sus fechas, para precargar el formulario. */
    @GetMapping("/{id}/series")
    SeriesPatternResponse seriesPattern(@AuthenticationPrincipal AppPrincipal user, @PathVariable long id) {
        return new SeriesPatternResponse(getBookingSeriesPattern.execute(new GetBookingSeriesPatternQuery(user.id(), id))
                .map(p -> new NewPatternView(p.intervalWeeks(), p.daysOfWeek(), p.until())).orElse(null));
    }

    /** Qué pasaría con cada fecha al aplicar el cambio a la serie, sin guardar nada. */
    @PostMapping("/{id}/series/preview")
    SeriesPreviewResponse previewSeriesUpdate(@AuthenticationPrincipal AppPrincipal user, @PathVariable long id,
                                              @Valid @RequestBody UpdateBookingSeriesRequest request) {
        return SeriesPreviewResponse.from(previewBookingSeriesUpdate.execute(request.toCommand(user.id(), id)));
    }

    /** Las fechas de una serie nueva y cuáles tienen conflicto, sin guardar nada. */
    @PostMapping("/recurring/preview")
    SeriesPreviewResponse previewRecurring(@AuthenticationPrincipal AppPrincipal user,
                                           @Valid @RequestBody CreateRecurringBookingRequest request) {
        return SeriesPreviewResponse.from(previewRecurringBooking.execute(recurringCommand(user.id(), request)));
    }

    /** Aplica motivo, color y emoji a las reservas siguientes de la serie (las que no han empezado). */
    @PutMapping("/{id}/series-style")
    List<BookingResponse> updateSeriesStyle(@AuthenticationPrincipal AppPrincipal user, @PathVariable long id,
                                            @Valid @RequestBody SeriesStyleRequest request) {
        return updateBookingSeriesStyle.execute(new UpdateBookingSeriesStyleCommand(user.id(), id,
                request.reason(), request.color(), request.emoji())).stream().map(BookingResponse::from).toList();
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
                user.id(), request.spaceId(), request.start(), request.end(), request.reason(),
                request.color(), request.emoji())));
    }

    @PostMapping("/recurring")
    @ResponseStatus(HttpStatus.CREATED)
    List<BookingResponse> createRecurring(@AuthenticationPrincipal AppPrincipal user,
                                          @Valid @RequestBody CreateRecurringBookingRequest request) {
        return createRecurringBooking.execute(recurringCommand(user.id(), request)).stream()
                .map(BookingResponse::from).toList();
    }

    private static CreateRecurringBookingCommand recurringCommand(long userId, CreateRecurringBookingRequest request) {
        return new CreateRecurringBookingCommand(userId, request.spaceId(), request.start(), request.end(),
                request.reason(), request.pattern(), request.color(), request.emoji(), request.conflictPolicy());
    }
}
