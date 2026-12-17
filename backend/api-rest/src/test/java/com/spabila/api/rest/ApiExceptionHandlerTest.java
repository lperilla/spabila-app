package com.spabila.api.rest;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.spabila.api.rest.security.SecurityImport;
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
import com.spabila.domain.shared.error.AffectsBookingsException;
import com.spabila.domain.shared.error.NotFoundException;
import com.spabila.domain.shared.error.RuleViolationException;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.ResultActions;

/** Cómo se traducen las excepciones del dominio a ProblemDetail (RFC 9457) con su {@code code}. */
@WebMvcTest(BookingController.class)
@SecurityImport
class ApiExceptionHandlerTest extends ApiTestSupport {

    @MockitoBean CreateBookingUseCase createBooking;
    @MockitoBean CreateRecurringBookingUseCase createRecurringBooking;
    @MockitoBean CancelBookingSeriesUseCase cancelBookingSeries;
    @MockitoBean com.spabila.domain.booking.port.in.UpdateBookingSeriesStyleUseCase updateBookingSeriesStyle;
    @MockitoBean com.spabila.domain.booking.port.in.UpdateBookingSeriesUseCase updateBookingSeries;
    @MockitoBean com.spabila.domain.booking.port.in.GetBookingSeriesPatternUseCase getBookingSeriesPattern;
    @MockitoBean com.spabila.domain.booking.port.in.PreviewBookingSeriesUpdateUseCase previewBookingSeriesUpdate;
    @MockitoBean com.spabila.domain.booking.port.in.PreviewRecurringBookingUseCase previewRecurringBooking;
    @MockitoBean CancelBookingUseCase cancelBooking;
    @MockitoBean FinishBookingUseCase finishBooking;
    @MockitoBean ExtendBookingUseCase extendBooking;
    @MockitoBean UpdateBookingUseCase updateBooking;
    @MockitoBean com.spabila.domain.booking.port.in.ListMyBookingSpacesUseCase listMyBookingSpaces;
    @MockitoBean ListMyBookingsUseCase listMyBookings;
    @MockitoBean SearchMyBookingsUseCase searchMyBookings;
    @MockitoBean ListSpaceAgendaUseCase listSpaceAgenda;
    @MockitoBean ListCalendarUseCase listCalendar;

    static Stream<Arguments> ruleViolations() {
        return Stream.of(
                Arguments.of("SLOT_UNAVAILABLE", 409),
                Arguments.of("SERIES_CONFLICT", 409),
                Arguments.of("EMAIL_TAKEN", 409),
                Arguments.of("NOT_OWNER", 403),
                Arguments.of("ACCOUNT_BLOCKED", 403),
                Arguments.of("BAD_CREDENTIALS", 401),
                Arguments.of("OUTSIDE_OPENING_HOURS", 422),
                Arguments.of("INVALID_RECURRENCE", 422));
    }

    private ResultActions cancel() throws Exception {
        return mvc.perform(post("/api/bookings/5/cancel").with(user()).with(csrf())
                .contentType(MediaType.APPLICATION_JSON));
    }

    @ParameterizedTest
    @MethodSource("ruleViolations")
    void cadaCodigoDeReglaTieneSuEstadoHttp(String code, int httpStatus) throws Exception {
        when(cancelBooking.execute(any())).thenThrow(new RuleViolationException(code, "mensaje"));

        cancel().andExpect(status().is(httpStatus))
                .andExpect(jsonPath("$.code").value(code))
                .andExpect(jsonPath("$.detail").value("mensaje"));
    }

    @Test
    void noEncontradoEs404() throws Exception {
        when(cancelBooking.execute(any())).thenThrow(new NotFoundException("Booking", 5));

        cancel().andExpect(status().isNotFound()).andExpect(jsonPath("$.code").exists());
    }

    @Test
    void lasReservasAfectadasVanEnLaRespuesta() throws Exception {
        when(cancelBooking.execute(any())).thenThrow(new AffectsBookingsException(List.of(3L, 4L)));

        cancel().andExpect(status().isConflict())
                .andExpect(jsonPath("$.bookingIds[0]").value(3))
                .andExpect(jsonPath("$.bookingIds[1]").value(4));
    }

    @Test
    void losConflictosDeUnaSerieVanEnLaRespuesta() throws Exception {
        when(cancelBooking.execute(any())).thenThrow(new com.spabila.domain.shared.error.SeriesUpdateConflictException(
                List.of(new com.spabila.domain.shared.error.SeriesUpdateConflictException.Conflict(
                        3L, java.time.Instant.parse("2030-02-01T09:00:00Z"), "SLOT_UNAVAILABLE"))));

        cancel().andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("SERIES_UPDATE_CONFLICT"))
                .andExpect(jsonPath("$.conflicts[0].bookingId").value(3))
                .andExpect(jsonPath("$.conflicts[0].code").value("SLOT_UNAVAILABLE"))
                .andExpect(jsonPath("$.conflicts[0].start").value("2030-02-01T09:00:00Z"));
    }

    @Test
    void unArgumentoInvalidoDelDominioEs400() throws Exception {
        when(cancelBooking.execute(any())).thenThrow(new IllegalArgumentException("dato incorrecto"));

        cancel().andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                .andExpect(jsonPath("$.detail").value("dato incorrecto"));
    }

    @Test
    void unCuerpoQueNoEsJsonEs400() throws Exception {
        mvc.perform(post("/api/bookings").with(user()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{no es json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
    }
}
