package com.spabila.domain.booking.port.in;

import com.spabila.domain.booking.command.SearchMyBookingsQuery;
import com.spabila.domain.booking.model.MyBooking;
import com.spabila.domain.shared.vo.PageResult;

public interface SearchMyBookingsUseCase {

    /** Una página de las reservas del usuario que cumplen los filtros, por inicio (ascendente o descendente). */
    PageResult<MyBooking> execute(SearchMyBookingsQuery query);
}
