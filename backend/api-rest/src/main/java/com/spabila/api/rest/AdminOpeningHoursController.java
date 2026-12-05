package com.spabila.api.rest;

import com.spabila.domain.location.command.ReplaceOpeningHoursCommand;
import com.spabila.domain.location.model.OpeningSlot;
import com.spabila.domain.location.port.in.GetOpeningHoursUseCase;
import com.spabila.domain.location.port.in.ReplaceOpeningHoursUseCase;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.web.bind.annotation.*;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;

@RestController
@RequestMapping("/api/admin/locations/{locationId}/hours")
class AdminOpeningHoursController {

    record SlotDto(@NotNull DayOfWeek day, @NotBlank String open, @NotBlank String close) {

        static SlotDto from(OpeningSlot s) {
            return new SlotDto(s.day(), s.open().toString(), s.close().toString());
        }

        OpeningSlot toDomain() {
            return new OpeningSlot(day, LocalTime.parse(open), LocalTime.parse(close));
        }
    }

    record HoursRequest(@NotNull @Valid List<SlotDto> slots) {
    }

    private final GetOpeningHoursUseCase getOpeningHours;
    private final ReplaceOpeningHoursUseCase replaceOpeningHours;

    AdminOpeningHoursController(GetOpeningHoursUseCase getOpeningHours,
                                ReplaceOpeningHoursUseCase replaceOpeningHours) {
        this.getOpeningHours = getOpeningHours;
        this.replaceOpeningHours = replaceOpeningHours;
    }

    @GetMapping
    List<SlotDto> get(@PathVariable long locationId) {
        return getOpeningHours.execute(locationId).stream().map(SlotDto::from).toList();
    }

    @PutMapping
    List<SlotDto> replace(@PathVariable long locationId, @Valid @RequestBody HoursRequest request) {
        var slots = request.slots().stream().map(SlotDto::toDomain).toList();
        return replaceOpeningHours.execute(new ReplaceOpeningHoursCommand(locationId, slots)).stream()
                .map(SlotDto::from).toList();
    }
}
