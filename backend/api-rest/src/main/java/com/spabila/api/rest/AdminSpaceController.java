package com.spabila.api.rest;

import com.spabila.domain.space.command.CreateSpaceCommand;
import com.spabila.domain.space.command.UpdateSpaceCommand;
import com.spabila.domain.space.model.Space;
import com.spabila.domain.space.port.in.ActivateSpaceUseCase;
import com.spabila.domain.space.port.in.CreateSpaceUseCase;
import com.spabila.domain.space.port.in.DeactivateSpaceUseCase;
import com.spabila.domain.space.port.in.ListSpacesUseCase;
import com.spabila.domain.space.port.in.UpdateSpaceUseCase;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/spaces")
class AdminSpaceController {

    record CreateSpaceRequest(@NotNull Long locationId, @NotBlank @Size(max = 150) String name,
                              @Size(max = 2000) String description, @NotNull @Positive Integer capacity,
                              @NotNull @Positive Integer minBookingMinutes) {
    }

    /** El lugar de un espacio no se puede cambiar, por eso no aparece aquí. */
    record UpdateSpaceRequest(@NotBlank @Size(max = 150) String name, @Size(max = 2000) String description,
                              @NotNull @Positive Integer capacity, @NotNull @Positive Integer minBookingMinutes) {
    }

    record ActiveRequest(@NotNull Boolean active) {
    }

    record SpaceDto(long id, long locationId, String name, String description, int capacity,
                    int minBookingMinutes, boolean active) {

        static SpaceDto from(Space s) {
            return new SpaceDto(s.id(), s.locationId(), s.name(), s.description(), s.capacity(),
                    s.minBookingMinutes(), s.active());
        }
    }

    private final ListSpacesUseCase listSpaces;
    private final CreateSpaceUseCase createSpace;
    private final UpdateSpaceUseCase updateSpace;
    private final ActivateSpaceUseCase activateSpace;
    private final DeactivateSpaceUseCase deactivateSpace;

    AdminSpaceController(ListSpacesUseCase listSpaces, CreateSpaceUseCase createSpace,
                         UpdateSpaceUseCase updateSpace, ActivateSpaceUseCase activateSpace,
                         DeactivateSpaceUseCase deactivateSpace) {
        this.listSpaces = listSpaces;
        this.createSpace = createSpace;
        this.updateSpace = updateSpace;
        this.activateSpace = activateSpace;
        this.deactivateSpace = deactivateSpace;
    }

    @GetMapping
    List<SpaceDto> list() {
        return listSpaces.execute().stream().map(SpaceDto::from).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    SpaceDto create(@Valid @RequestBody CreateSpaceRequest request) {
        return SpaceDto.from(createSpace.execute(new CreateSpaceCommand(request.locationId(), request.name(),
                request.description(), request.capacity(), request.minBookingMinutes())));
    }

    @PutMapping("/{id}")
    SpaceDto update(@PathVariable long id, @Valid @RequestBody UpdateSpaceRequest request) {
        return SpaceDto.from(updateSpace.execute(new UpdateSpaceCommand(id, request.name(),
                request.description(), request.capacity(), request.minBookingMinutes())));
    }

    @PostMapping("/{id}/active")
    SpaceDto setActive(@PathVariable long id, @Valid @RequestBody ActiveRequest request) {
        return SpaceDto.from(request.active() ? activateSpace.execute(id) : deactivateSpace.execute(id));
    }
}
