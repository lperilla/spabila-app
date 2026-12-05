package com.spabila.domain.location.port.out;

import com.spabila.domain.location.model.OpeningSlot;

import java.util.List;
import java.util.Map;

public interface OpeningHoursPort {

    List<OpeningSlot> find(long locationId);

    Map<Long, List<OpeningSlot>> findAll();

    /** Sustituye todos los tramos del lugar de forma atómica. */
    void replace(long locationId, List<OpeningSlot> slots);
}
