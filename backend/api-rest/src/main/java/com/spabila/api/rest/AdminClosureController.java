package com.spabila.api.rest;

import com.spabila.domain.location.command.AddClosureCommand;
import com.spabila.domain.location.command.RemoveClosureCommand;
import com.spabila.domain.location.model.Closure;
import com.spabila.domain.location.port.in.AddClosureUseCase;
import com.spabila.domain.location.port.in.ListClosuresUseCase;
import com.spabila.domain.location.port.in.RemoveClosureUseCase;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/admin/locations/{locationId}/closures")
class AdminClosureController {

    record ClosureRequest(@NotNull Instant start, @NotNull Instant end, @Size(max = 255) String reason) {
    }

    record ClosureDto(long id, Instant start, Instant end, String reason) {

        static ClosureDto from(Closure c) {
            return new ClosureDto(c.id(), c.interval().start(), c.interval().end(), c.reason());
        }
    }

    private final ListClosuresUseCase listClosures;
    private final AddClosureUseCase addClosure;
    private final RemoveClosureUseCase removeClosure;

    AdminClosureController(ListClosuresUseCase listClosures, AddClosureUseCase addClosure,
                           RemoveClosureUseCase removeClosure) {
        this.listClosures = listClosures;
        this.addClosure = addClosure;
        this.removeClosure = removeClosure;
    }

    @GetMapping
    List<ClosureDto> list(@PathVariable long locationId) {
        return listClosures.execute(locationId).stream().map(ClosureDto::from).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ClosureDto add(@PathVariable long locationId, @Valid @RequestBody ClosureRequest request) {
        return ClosureDto.from(addClosure.execute(new AddClosureCommand(
                locationId, request.start(), request.end(), request.reason())));
    }

    @DeleteMapping("/{closureId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void remove(@PathVariable long locationId, @PathVariable long closureId) {
        removeClosure.execute(new RemoveClosureCommand(locationId, closureId));
    }
}
