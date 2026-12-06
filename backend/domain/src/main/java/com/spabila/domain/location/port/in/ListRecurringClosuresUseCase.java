package com.spabila.domain.location.port.in;

import com.spabila.domain.location.model.RecurringClosure;

import java.util.List;

public interface ListRecurringClosuresUseCase {

    /** Cierres repetidos del lugar que aún pueden aplicarse (los que ya terminaron no se devuelven). */
    List<RecurringClosure> execute(long locationId);
}
