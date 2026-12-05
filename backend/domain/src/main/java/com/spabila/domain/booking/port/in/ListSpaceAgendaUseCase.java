package com.spabila.domain.booking.port.in;

import com.spabila.domain.booking.command.ListSpaceAgendaQuery;
import com.spabila.domain.shared.vo.TimeInterval;

import java.util.List;

public interface ListSpaceAgendaUseCase {

    /** Tramos ocupados del espacio dentro del rango pedido (sin datos de quién reservó). */
    List<TimeInterval> execute(ListSpaceAgendaQuery query);
}
