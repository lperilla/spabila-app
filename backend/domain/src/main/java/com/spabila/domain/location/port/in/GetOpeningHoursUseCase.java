package com.spabila.domain.location.port.in;

import com.spabila.domain.location.model.OpeningSlot;

import java.util.List;

public interface GetOpeningHoursUseCase {

    List<OpeningSlot> execute(long locationId);
}
