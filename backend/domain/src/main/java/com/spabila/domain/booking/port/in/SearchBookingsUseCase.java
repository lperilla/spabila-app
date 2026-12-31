package com.spabila.domain.booking.port.in;

import com.spabila.domain.booking.command.SearchBookingsQuery;
import com.spabila.domain.booking.model.BookingSummary;
import com.spabila.domain.shared.vo.PageResult;

public interface SearchBookingsUseCase {

    /** Una página de reservas de cualquier persona que cumplen los filtros, por inicio (ascendente o descendente). */
    PageResult<BookingSummary> execute(SearchBookingsQuery query);
}
