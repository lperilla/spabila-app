package com.spabila.domain.location.command;

import com.spabila.domain.location.model.OpeningSlot;

import java.util.List;

public record ReplaceOpeningHoursCommand(long locationId, List<OpeningSlot> slots) {
}
