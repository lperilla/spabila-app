package com.spabila.api.rest;

import com.spabila.domain.location.command.AddRecurringClosureCommand;
import com.spabila.domain.location.command.RemoveRecurringClosureCommand;
import com.spabila.domain.location.model.RecurringClosure;
import com.spabila.domain.location.port.in.AddRecurringClosureUseCase;
import com.spabila.domain.location.port.in.ListRecurringClosuresUseCase;
import com.spabila.domain.location.port.in.RemoveRecurringClosureUseCase;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

/** Cierres que se repiten cada semana en una franja horaria (hora de comida, fines de semana…). */
@RestController
@RequestMapping("/api/admin/locations/{locationId}/recurring-closures")
class AdminRecurringClosureController {

    record RecurringClosureRequest(@NotEmpty Set<DayOfWeek> days, @NotNull LocalTime start, @NotNull LocalTime end,
                                   LocalDate validFrom, LocalDate validUntil, @Size(max = 255) String reason) {
    }

    record RecurringClosureDto(long id, List<DayOfWeek> days, String start, String end, LocalDate validFrom,
                               LocalDate validUntil, String reason) {

        static RecurringClosureDto from(RecurringClosure c) {
            return new RecurringClosureDto(c.id(), c.days().stream().sorted(Comparator.naturalOrder()).toList(),
                    c.start().toString(), c.end().toString(), c.validFrom(), c.validUntil(), c.reason());
        }
    }

    private final ListRecurringClosuresUseCase listClosures;
    private final AddRecurringClosureUseCase addClosure;
    private final RemoveRecurringClosureUseCase removeClosure;

    AdminRecurringClosureController(ListRecurringClosuresUseCase listClosures, AddRecurringClosureUseCase addClosure,
                                    RemoveRecurringClosureUseCase removeClosure) {
        this.listClosures = listClosures;
        this.addClosure = addClosure;
        this.removeClosure = removeClosure;
    }

    @GetMapping
    List<RecurringClosureDto> list(@PathVariable long locationId) {
        return listClosures.execute(locationId).stream().map(RecurringClosureDto::from).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    RecurringClosureDto add(@PathVariable long locationId, @Valid @RequestBody RecurringClosureRequest request) {
        return RecurringClosureDto.from(addClosure.execute(new AddRecurringClosureCommand(locationId,
                request.days(), request.start(), request.end(), request.validFrom(), request.validUntil(),
                request.reason())));
    }

    @DeleteMapping("/{closureId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void remove(@PathVariable long locationId, @PathVariable long closureId) {
        removeClosure.execute(new RemoveRecurringClosureCommand(locationId, closureId));
    }
}
