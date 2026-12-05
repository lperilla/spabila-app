package com.spabila.api.rest;

import com.spabila.domain.location.command.CreateLocationCommand;
import com.spabila.domain.location.command.UpdateLocationCommand;
import com.spabila.domain.location.model.Location;
import com.spabila.domain.location.port.in.ActivateLocationUseCase;
import com.spabila.domain.location.port.in.CreateLocationUseCase;
import com.spabila.domain.location.port.in.DeactivateLocationUseCase;
import com.spabila.domain.location.port.in.ListLocationsUseCase;
import com.spabila.domain.location.port.in.UpdateLocationUseCase;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/locations")
class AdminLocationController {

    record LocationRequest(@NotBlank @Size(max = 150) String name, @Size(max = 2000) String description,
                           @Size(max = 255) String address, @NotBlank String timezone) {
    }

    record LocationDto(long id, String name, String description, String address, String timezone, boolean active) {

        static LocationDto from(Location l) {
            return new LocationDto(l.id(), l.name(), l.description(), l.address(), l.timezone().getId(), l.active());
        }
    }

    record ActiveRequest(@NotNull Boolean active) {
    }

    private final ListLocationsUseCase listLocations;
    private final CreateLocationUseCase createLocation;
    private final UpdateLocationUseCase updateLocation;
    private final ActivateLocationUseCase activateLocation;
    private final DeactivateLocationUseCase deactivateLocation;

    AdminLocationController(ListLocationsUseCase listLocations, CreateLocationUseCase createLocation,
                            UpdateLocationUseCase updateLocation, ActivateLocationUseCase activateLocation,
                            DeactivateLocationUseCase deactivateLocation) {
        this.listLocations = listLocations;
        this.createLocation = createLocation;
        this.updateLocation = updateLocation;
        this.activateLocation = activateLocation;
        this.deactivateLocation = deactivateLocation;
    }

    @GetMapping
    List<LocationDto> list() {
        return listLocations.execute().stream().map(LocationDto::from).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    LocationDto create(@Valid @RequestBody LocationRequest request) {
        return LocationDto.from(createLocation.execute(new CreateLocationCommand(
                request.name(), request.description(), request.address(), request.timezone())));
    }

    @PutMapping("/{id}")
    LocationDto update(@PathVariable long id, @Valid @RequestBody LocationRequest request) {
        return LocationDto.from(updateLocation.execute(new UpdateLocationCommand(
                id, request.name(), request.description(), request.address(), request.timezone())));
    }

    @PostMapping("/{id}/active")
    LocationDto setActive(@PathVariable long id, @Valid @RequestBody ActiveRequest request) {
        return LocationDto.from(request.active() ? activateLocation.execute(id) : deactivateLocation.execute(id));
    }
}
