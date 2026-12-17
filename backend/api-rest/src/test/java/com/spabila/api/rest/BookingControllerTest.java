package com.spabila.api.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.spabila.api.rest.security.SecurityImport;
import com.spabila.domain.booking.command.CreateBookingCommand;
import com.spabila.domain.booking.command.CreateRecurringBookingCommand;
import com.spabila.domain.booking.command.ListCalendarQuery;
import com.spabila.domain.booking.model.Booking;
import com.spabila.domain.booking.model.CalendarEntry;
import com.spabila.domain.booking.port.in.CancelBookingSeriesUseCase;
import com.spabila.domain.booking.port.in.CancelBookingUseCase;
import com.spabila.domain.booking.port.in.CreateBookingUseCase;
import com.spabila.domain.booking.port.in.CreateRecurringBookingUseCase;
import com.spabila.domain.booking.port.in.ExtendBookingUseCase;
import com.spabila.domain.booking.port.in.UpdateBookingUseCase;
import com.spabila.domain.booking.port.in.FinishBookingUseCase;
import com.spabila.domain.booking.port.in.ListCalendarUseCase;
import com.spabila.domain.booking.port.in.ListMyBookingsUseCase;
import com.spabila.domain.booking.port.in.SearchMyBookingsUseCase;
import com.spabila.domain.booking.port.in.ListSpaceAgendaUseCase;
import com.spabila.domain.shared.vo.TimeInterval;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.ResultActions;

@WebMvcTest(BookingController.class)
@SecurityImport
class BookingControllerTest extends ApiTestSupport {

    private static final Instant START = Instant.parse("2030-02-01T09:00:00Z");
    private static final Instant END = Instant.parse("2030-02-01T10:00:00Z");

    @MockitoBean CreateBookingUseCase createBooking;
    @MockitoBean CreateRecurringBookingUseCase createRecurringBooking;
    @MockitoBean CancelBookingSeriesUseCase cancelBookingSeries;
    @MockitoBean CancelBookingUseCase cancelBooking;
    @MockitoBean FinishBookingUseCase finishBooking;
    @MockitoBean ExtendBookingUseCase extendBooking;
    @MockitoBean UpdateBookingUseCase updateBooking;
    @MockitoBean com.spabila.domain.booking.port.in.ListMyBookingSpacesUseCase listMyBookingSpaces;
    @MockitoBean com.spabila.domain.booking.port.in.UpdateBookingSeriesStyleUseCase updateBookingSeriesStyle;
    @MockitoBean com.spabila.domain.booking.port.in.UpdateBookingSeriesUseCase updateBookingSeries;
    @MockitoBean com.spabila.domain.booking.port.in.GetBookingSeriesPatternUseCase getBookingSeriesPattern;
    @MockitoBean com.spabila.domain.booking.port.in.PreviewBookingSeriesUpdateUseCase previewBookingSeriesUpdate;
    @MockitoBean com.spabila.domain.booking.port.in.PreviewRecurringBookingUseCase previewRecurringBooking;
    @MockitoBean ListMyBookingsUseCase listMyBookings;
    @MockitoBean SearchMyBookingsUseCase searchMyBookings;
    @MockitoBean ListSpaceAgendaUseCase listSpaceAgenda;
    @MockitoBean ListCalendarUseCase listCalendar;

    private static Booking stored(long id) {
        return new Booking(id, 7, 3, new TimeInterval(START, END), com.spabila.domain.booking.model.BookingStatus.CONFIRMED,
                "reunión", null);
    }

    private ResultActions postJson(String url, String body) throws Exception {
        return mvc.perform(post(url).with(user()).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    void laBusquedaPaginadaTraduceLosFiltrosYDevuelveLaPagina() throws Exception {
        var item = new com.spabila.domain.booking.model.MyBooking(5, 3, "Sala 1", 1, "Sede",
                java.time.ZoneId.of("Europe/Madrid"), new TimeInterval(START, END), "reunión", true,
                com.spabila.domain.booking.model.BookingStatus.CANCELLED, "sky", "🙏");
        when(searchMyBookings.execute(any())).thenReturn(
                new com.spabila.domain.shared.vo.PageResult<>(java.util.List.of(item), 2, 25, 61));

        mvc.perform(get("/api/bookings/mine/search").with(user())
                        .param("spaceId", "3").param("locationId", "1").param("status", "CANCELLED")
                        .param("recurring", "true").param("q", " reunión ").param("dir", "desc")
                        .param("from", "2030-01-01T00:00:00Z").param("to", "2030-03-01T00:00:00Z")
                        .param("page", "2").param("size", "25"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(61))
                .andExpect(jsonPath("$.page").value(2))
                .andExpect(jsonPath("$.size").value(25))
                .andExpect(jsonPath("$.items[0].id").value(5))
                .andExpect(jsonPath("$.items[0].status").value("CANCELLED"))
                .andExpect(jsonPath("$.items[0].color").value("sky"))
                .andExpect(jsonPath("$.items[0].emoji").value("🙏"))
                .andExpect(jsonPath("$.items[0].locationId").value(1))
                .andExpect(jsonPath("$.items[0].recurring").value(true));

        var captor = ArgumentCaptor.forClass(com.spabila.domain.booking.command.SearchMyBookingsQuery.class);
        verify(searchMyBookings).execute(captor.capture());
        var query = captor.getValue();
        assertThat(query.userId()).isEqualTo(7);
        assertThat(query.locationId()).isEqualTo(1L);
        assertThat(query.criteria()).isEqualTo(new com.spabila.domain.booking.model.BookingSearchCriteria(
                java.util.Set.of(3L), Instant.parse("2030-01-01T00:00:00Z"), Instant.parse("2030-03-01T00:00:00Z"),
                com.spabila.domain.booking.model.BookingStatusFilter.CANCELLED, true, "reunión", true, 2, 25));
    }

    @Test
    void laBusquedaSinParametrosUsaLosValoresPorDefecto() throws Exception {
        when(searchMyBookings.execute(any())).thenReturn(
                new com.spabila.domain.shared.vo.PageResult<>(java.util.List.of(), 0, 10, 0));

        mvc.perform(get("/api/bookings/mine/search").with(user())).andExpect(status().isOk());

        var captor = ArgumentCaptor.forClass(com.spabila.domain.booking.command.SearchMyBookingsQuery.class);
        verify(searchMyBookings).execute(captor.capture());
        var c = captor.getValue().criteria();
        assertThat(c.status()).isEqualTo(com.spabila.domain.booking.model.BookingStatusFilter.UPCOMING);
        assertThat(c.page()).isZero();
        assertThat(c.size()).isEqualTo(10);
        assertThat(c.newestFirst()).isFalse();
    }

    @Test
    void lasSalasConReservasPropiasUsanLosFiltrosYElUsuarioDeLaSesion() throws Exception {
        when(listMyBookingSpaces.execute(any())).thenReturn(java.util.List.of(
                new com.spabila.domain.booking.model.MyBookingSpace(3, "Sala 3", 1, "Templo")));

        mvc.perform(get("/api/bookings/mine/spaces").with(user()).param("status", "PAST").param("q", "yoga")
                        .param("spaceId", "9"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].spaceId").value(3))
                .andExpect(jsonPath("$[0].locationName").value("Templo"));

        var captor = ArgumentCaptor.forClass(com.spabila.domain.booking.command.SearchMyBookingsQuery.class);
        verify(listMyBookingSpaces).execute(captor.capture());
        assertThat(captor.getValue().userId()).isEqualTo(7);
        assertThat(captor.getValue().criteria().status())
                .isEqualTo(com.spabila.domain.booking.model.BookingStatusFilter.PAST);
        assertThat(captor.getValue().criteria().spaceIds()).isEmpty(); // el filtro de sala no limita las opciones
    }

    @Test
    void lasSalasConReservasPropiasRequierenSesion() throws Exception {
        mvc.perform(get("/api/bookings/mine/spaces")).andExpect(status().isUnauthorized());
        verifyNoInteractions(listMyBookingSpaces);
    }

    @Test
    void laBusquedaRequiereSesion() throws Exception {
        mvc.perform(get("/api/bookings/mine/search")).andExpect(status().isUnauthorized());
        verifyNoInteractions(searchMyBookings);
    }

    @Test
    void unTamanoDePaginaFueraDeRangoEsUnaRegla422() throws Exception {
        mvc.perform(get("/api/bookings/mine/search").with(user()).param("size", "500"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("INVALID_SEARCH"));
    }

    @Test
    void creaUnaReservaConElUsuarioDeLaSesion() throws Exception {
        when(createBooking.execute(any())).thenReturn(stored(10));

        postJson("/api/bookings", """
                {"spaceId":3,"start":"2030-02-01T09:00:00Z","end":"2030-02-01T10:00:00Z","reason":"reunión"}""")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.recurring").value(false));

        var captor = ArgumentCaptor.forClass(CreateBookingCommand.class);
        verify(createBooking).execute(captor.capture());
        assertThat(captor.getValue()).isEqualTo(new CreateBookingCommand(7, 3, START, END, "reunión"));
    }

    @Test
    void sinEspacioLaPeticionEsInvalida() throws Exception {
        postJson("/api/bookings", "{\"start\":\"2030-02-01T09:00:00Z\",\"end\":\"2030-02-01T10:00:00Z\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));

        verifyNoInteractions(createBooking);
    }

    @Test
    void unMotivoDemasiadoLargoSeRechaza() throws Exception {
        postJson("/api/bookings", "{\"spaceId\":3,\"start\":\"2030-02-01T09:00:00Z\",\"end\":\"2030-02-01T10:00:00Z\","
                + "\"reason\":\"" + "x".repeat(256) + "\"}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void unaFechaMalFormadaDaInvalidInput() throws Exception {
        postJson("/api/bookings", "{\"spaceId\":3,\"start\":\"mañana\",\"end\":\"2030-02-01T10:00:00Z\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
    }

    @Test
    void laSerieAceptaPatronSemanalConDiasYFechaLimite() throws Exception {
        when(createRecurringBooking.execute(any())).thenReturn(List.of(stored(1), stored(2)));

        postJson("/api/bookings/recurring", """
                {"spaceId":3,"start":"2030-02-01T09:00:00Z","end":"2030-02-01T10:00:00Z",
                 "intervalWeeks":2,"daysOfWeek":["MONDAY","FRIDAY"],"until":"2030-03-31"}""")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.length()").value(2));

        var captor = ArgumentCaptor.forClass(CreateRecurringBookingCommand.class);
        verify(createRecurringBooking).execute(captor.capture());
        var pattern = captor.getValue().pattern();
        assertThat(pattern.intervalWeeks()).isEqualTo(2);
        assertThat(pattern.daysOfWeek()).isEqualTo(Set.of(DayOfWeek.MONDAY, DayOfWeek.FRIDAY));
        assertThat(pattern.until()).isEqualTo(LocalDate.of(2030, 3, 31));
        assertThat(pattern.occurrences()).isNull();
    }

    @Test
    void laPeticionAntiguaSoloConOccurrencesSigueFuncionando() throws Exception {
        when(createRecurringBooking.execute(any())).thenReturn(List.of(stored(1), stored(2), stored(3)));

        postJson("/api/bookings/recurring", """
                {"spaceId":3,"start":"2030-02-01T09:00:00Z","end":"2030-02-01T10:00:00Z","occurrences":3}""")
                .andExpect(status().isCreated());

        var captor = ArgumentCaptor.forClass(CreateRecurringBookingCommand.class);
        verify(createRecurringBooking).execute(captor.capture());
        assertThat(captor.getValue().pattern().intervalWeeks()).isEqualTo(1);
        assertThat(captor.getValue().pattern().occurrences()).isEqualTo(3);
    }

    @Test
    void laSerieRechazaRepeticionesEIntervalosFueraDeRango() throws Exception {
        String base = "\"spaceId\":3,\"start\":\"2030-02-01T09:00:00Z\",\"end\":\"2030-02-01T10:00:00Z\"";

        postJson("/api/bookings/recurring", "{" + base + ",\"occurrences\":1}").andExpect(status().isBadRequest());
        postJson("/api/bookings/recurring", "{" + base + ",\"occurrences\":53}").andExpect(status().isBadRequest());
        postJson("/api/bookings/recurring", "{" + base + ",\"occurrences\":3,\"intervalWeeks\":0}")
                .andExpect(status().isBadRequest());
        postJson("/api/bookings/recurring", "{" + base + ",\"occurrences\":3,\"daysOfWeek\":[\"FUNDAY\"]}")
                .andExpect(status().isBadRequest());

        verifyNoInteractions(createRecurringBooking);
    }

    @Test
    void sinFinNiRepeticionesElDominioRechazaElPatron() throws Exception {
        postJson("/api/bookings/recurring", """
                {"spaceId":3,"start":"2030-02-01T09:00:00Z","end":"2030-02-01T10:00:00Z"}""")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("INVALID_RECURRENCE"));
    }

    @Test
    void elCalendarioDeOtrosExponeMotivoColorYEmojiPeroNoElCorreo() throws Exception {
        when(listCalendar.execute(any())).thenReturn(List.of(
                new CalendarEntry(null, 3, new TimeInterval(START, END), false, "Ana Pérez", "Coro", false,
                        "emerald", "👨‍👩‍👧")));

        mvc.perform(get("/api/bookings/calendar").with(user())
                        .param("locationId", "1").param("from", START.toString()).param("to", END.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].bookedBy").value("Ana Pérez"))
                .andExpect(jsonPath("$[0].manageable").value(false))
                .andExpect(jsonPath("$[0].id").doesNotExist())
                .andExpect(jsonPath("$[0].reason").value("Coro"))
                .andExpect(jsonPath("$[0].color").value("emerald"))
                .andExpect(jsonPath("$[0].emoji").value("👨‍👩‍👧"))
                .andExpect(jsonPath("$[0].email").doesNotExist());

        var captor = ArgumentCaptor.forClass(ListCalendarQuery.class);
        verify(listCalendar).execute(captor.capture());
        assertThat(captor.getValue().viewerId()).isEqualTo(7);
        assertThat(captor.getValue().spaceId()).isNull();
    }

    @Test
    void crearPasaElColorYElEmojiAlCasoDeUso() throws Exception {
        when(createBooking.execute(any())).thenReturn(stored(10));

        postJson("/api/bookings", """
                {"spaceId":3,"start":"2030-02-01T09:00:00Z","end":"2030-02-01T10:00:00Z",
                 "reason":"Coro","color":"rose","emoji":"🛠️"}""").andExpect(status().isCreated());

        var captor = ArgumentCaptor.forClass(com.spabila.domain.booking.command.CreateBookingCommand.class);
        verify(createBooking).execute(captor.capture());
        assertThat(captor.getValue().color()).isEqualTo("rose");
        assertThat(captor.getValue().emoji()).isEqualTo("🛠️");
    }

    @Test
    void editarSinColorNiEmojiLosEnviaNulosParaQuitarlos() throws Exception {
        when(updateBooking.execute(any())).thenReturn(stored(10));

        mvc.perform(put("/api/bookings/10").with(user()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"spaceId":3,"start":"2030-02-01T09:00:00Z","end":"2030-02-01T10:00:00Z"}"""))
                .andExpect(status().isOk());

        var captor = ArgumentCaptor.forClass(com.spabila.domain.booking.command.UpdateBookingCommand.class);
        verify(updateBooking).execute(captor.capture());
        assertThat(captor.getValue().color()).isNull();
        assertThat(captor.getValue().emoji()).isNull();
    }

    @Test
    void aplicarElEstiloALasSiguientesDeLaSerieEnviaMotivoColorYEmoji() throws Exception {
        when(updateBookingSeriesStyle.execute(any())).thenReturn(List.of(stored(11), stored(12)));

        mvc.perform(put("/api/bookings/10/series-style").with(user()).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"reason":"Yoga","color":"teal","emoji":"🧘"}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        var captor = ArgumentCaptor.forClass(com.spabila.domain.booking.command.UpdateBookingSeriesStyleCommand.class);
        verify(updateBookingSeriesStyle).execute(captor.capture());
        assertThat(captor.getValue().bookingId()).isEqualTo(10);
        assertThat(captor.getValue().reason()).isEqualTo("Yoga");
        assertThat(captor.getValue().color()).isEqualTo("teal");
        assertThat(captor.getValue().emoji()).isEqualTo("🧘");
    }

    @Test
    void modificarLaSerieEnviaElAlcanceExplicito() throws Exception {
        when(updateBookingSeries.execute(any())).thenReturn(List.of(stored(10), stored(11)));

        mvc.perform(put("/api/bookings/10/series").with(user()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"scope":"THIS_AND_FOLLOWING","spaceId":3,"start":"2030-02-01T09:00:00Z",
                         "end":"2030-02-01T10:00:00Z","reason":"Yoga"}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        var captor = ArgumentCaptor.forClass(com.spabila.domain.booking.command.UpdateBookingSeriesCommand.class);
        verify(updateBookingSeries).execute(captor.capture());
        assertThat(captor.getValue().scope()).isEqualTo(com.spabila.domain.booking.model.EditScope.THIS_AND_FOLLOWING);
        assertThat(captor.getValue().bookingId()).isEqualTo(10);
    }

    @Test
    void modificarLaSerieSinAlcanceOConUnoInvalidoEs400SinLlamarAlCasoDeUso() throws Exception {
        for (String scope : new String[]{"", "\"scope\":null,", "\"scope\":\"ALL\","}) {
            mvc.perform(put("/api/bookings/10/series").with(user()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                    .content("{" + scope + "\"spaceId\":3,\"start\":\"2030-02-01T09:00:00Z\",\"end\":\"2030-02-01T10:00:00Z\"}"))
                    .andExpect(status().isBadRequest());
        }
        verifyNoInteractions(updateBookingSeries);
    }

    @Test
    void modificarLaSerieAceptaPatronNuevoYPoliticaDeConflictos() throws Exception {
        when(updateBookingSeries.execute(any())).thenReturn(List.of(stored(10)));

        mvc.perform(put("/api/bookings/10/series").with(user()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"scope":"THIS_AND_FOLLOWING","spaceId":3,"start":"2030-02-01T09:00:00Z",
                         "end":"2030-02-01T10:00:00Z","conflictPolicy":"SKIP_CONFLICTS",
                         "pattern":{"intervalWeeks":2,"daysOfWeek":["MONDAY","FRIDAY"],"occurrences":6}}"""))
                .andExpect(status().isOk());

        var captor = ArgumentCaptor.forClass(com.spabila.domain.booking.command.UpdateBookingSeriesCommand.class);
        verify(updateBookingSeries).execute(captor.capture());
        assertThat(captor.getValue().conflictPolicy())
                .isEqualTo(com.spabila.domain.booking.model.ConflictPolicy.SKIP_CONFLICTS);
        assertThat(captor.getValue().pattern().intervalWeeks()).isEqualTo(2);
        assertThat(captor.getValue().pattern().daysOfWeek())
                .containsExactlyInAnyOrder(java.time.DayOfWeek.MONDAY, java.time.DayOfWeek.FRIDAY);
    }

    @Test
    void sinPoliticaNiPatronElComandoVaConLosValoresPorDefecto() throws Exception {
        when(updateBookingSeries.execute(any())).thenReturn(List.of(stored(10)));

        mvc.perform(put("/api/bookings/10/series").with(user()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"scope":"ENTIRE_SERIES","spaceId":3,"start":"2030-02-01T09:00:00Z","end":"2030-02-01T10:00:00Z"}"""))
                .andExpect(status().isOk());

        var captor = ArgumentCaptor.forClass(com.spabila.domain.booking.command.UpdateBookingSeriesCommand.class);
        verify(updateBookingSeries).execute(captor.capture());
        assertThat(captor.getValue().conflictPolicy()).isNull(); // el caso de uso lo trata como FAIL
        assertThat(captor.getValue().pattern()).isNull();
    }

    @Test
    void laVistaPreviaDeUnaSerieDevuelveElEstadoDeCadaFecha() throws Exception {
        var interval = new com.spabila.domain.shared.vo.TimeInterval(Instant.parse("2030-02-01T09:00:00Z"),
                Instant.parse("2030-02-01T10:00:00Z"));
        when(previewRecurringBooking.execute(any())).thenReturn(new com.spabila.domain.booking.model.SeriesPreview(List.of(
                new com.spabila.domain.booking.model.SeriesPreviewItem(null, interval,
                        com.spabila.domain.booking.model.PreviewState.CONFLICT, "SLOT_UNAVAILABLE"))));

        mvc.perform(post("/api/bookings/recurring/preview").with(user()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"spaceId":3,"start":"2030-02-01T09:00:00Z","end":"2030-02-01T10:00:00Z","occurrences":3}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].state").value("CONFLICT"))
                .andExpect(jsonPath("$.items[0].code").value("SLOT_UNAVAILABLE"))
                .andExpect(jsonPath("$.items[0].skippable").value(true))
                .andExpect(jsonPath("$.hasConflicts").value(true))
                .andExpect(jsonPath("$.hasBlockingConflicts").value(false));
    }

    @Test
    void elPatronDeLaSerieSeDevuelveODeNullSiNoSeDeduce() throws Exception {
        when(getBookingSeriesPattern.execute(any())).thenReturn(java.util.Optional.of(
                new com.spabila.domain.booking.model.RecurrencePattern(2, java.util.Set.of(java.time.DayOfWeek.MONDAY),
                        null, java.time.LocalDate.of(2030, 3, 1))));

        mvc.perform(get("/api/bookings/10/series").with(user())).andExpect(status().isOk())
                .andExpect(jsonPath("$.pattern.intervalWeeks").value(2))
                .andExpect(jsonPath("$.pattern.daysOfWeek[0]").value("MONDAY"))
                .andExpect(jsonPath("$.pattern.until").value("2030-03-01"));

        when(getBookingSeriesPattern.execute(any())).thenReturn(java.util.Optional.empty());
        mvc.perform(get("/api/bookings/10/series").with(user())).andExpect(status().isOk())
                .andExpect(jsonPath("$.pattern").doesNotExist());
        mvc.perform(get("/api/bookings/10/series")).andExpect(status().isUnauthorized());
    }

    @Test
    void lasVistasPreviasExigenSesionYCsrf() throws Exception {
        mvc.perform(post("/api/bookings/recurring/preview").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{}")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/bookings/10/series/preview").with(user()).contentType(MediaType.APPLICATION_JSON)
                .content("{}")).andExpect(status().isForbidden());
        verifyNoInteractions(previewRecurringBooking, previewBookingSeriesUpdate);
    }

    @Test
    void modificarLaSerieExigeSesionYCsrf() throws Exception {
        mvc.perform(put("/api/bookings/10/series").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{}")).andExpect(status().isUnauthorized());
        mvc.perform(put("/api/bookings/10/series").with(user()).contentType(MediaType.APPLICATION_JSON)
                .content("{}")).andExpect(status().isForbidden());
    }

    @Test
    void aplicarElEstiloALaSerieExigeSesionYCsrf() throws Exception {
        mvc.perform(put("/api/bookings/10/series-style").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{}")).andExpect(status().isUnauthorized());
        mvc.perform(put("/api/bookings/10/series-style").with(user()).contentType(MediaType.APPLICATION_JSON)
                .content("{}")).andExpect(status().isForbidden());
    }

    @Test
    void unColorOEmojiInvalidosSeTraducenA422ConSuCodigo() throws Exception {
        when(createBooking.execute(any()))
                .thenThrow(new com.spabila.domain.shared.error.RuleViolationException("INVALID_COLOR", "no"));

        postJson("/api/bookings", """
                {"spaceId":3,"start":"2030-02-01T09:00:00Z","end":"2030-02-01T10:00:00Z","color":"#ff0000"}""")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("INVALID_COLOR"));
    }

    @Test
    void cancelarUsaElUsuarioDeLaSesionYElIdDeLaRuta() throws Exception {
        when(cancelBooking.execute(any())).thenReturn(stored(10));

        postJson("/api/bookings/10/cancel", "").andExpect(status().isOk());

        var captor = ArgumentCaptor.forClass(com.spabila.domain.booking.command.CancelBookingCommand.class);
        verify(cancelBooking).execute(captor.capture());
        assertThat(captor.getValue().actorId()).isEqualTo(7);
        assertThat(captor.getValue().bookingId()).isEqualTo(10);
    }

    @Test
    void sinSesionNoSePuedeReservar() throws Exception {
        mvc.perform(post("/api/bookings").with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
    }
}
