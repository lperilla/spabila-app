package com.spabila.api.rest;

import com.spabila.domain.location.model.CatalogLocation;
import com.spabila.domain.location.port.in.ListCatalogUseCase;
import com.spabila.domain.location.port.in.ListClosuresUseCase;
import com.spabila.domain.location.port.in.ListRecurringClosuresUseCase;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** Catálogo para quien reserva: lugares activos con sus espacios activos y su horario semanal. */
@RestController
@RequestMapping("/api/catalog")
class CatalogController {

    record SlotDto(DayOfWeek day, String open, String close) {
    }

    record SpaceDto(long id, String name, String description, int capacity, int minBookingMinutes) {
    }

    record LocationDto(long id, String name, String description, String address, String timezone,
                       List<SlotDto> openingHours, List<SpaceDto> spaces) {

        static LocationDto from(CatalogLocation c) {
            var l = c.location();
            return new LocationDto(l.id(), l.name(), l.description(), l.address(), l.timezone().getId(),
                    c.openingHours().stream()
                            .map(s -> new SlotDto(s.day(), s.open().toString(), s.close().toString())).toList(),
                    c.spaces().stream()
                            .map(s -> new SpaceDto(s.id(), s.name(), s.description(), s.capacity(),
                                    s.minBookingMinutes())).toList());
        }
    }

    /** Cierre excepcional visible para quien reserva: el tramo y el motivo, nada más. */
    record ClosureDto(Instant start, Instant end, String reason) {
    }

    /** Cierre semanal en una franja horaria visible para quien reserva: días, franja, fechas y motivo. */
    record RecurringClosureDto(List<DayOfWeek> days, String start, String end, LocalDate validFrom,
                               LocalDate validUntil, String reason) {
    }

    private final ListCatalogUseCase listCatalog;
    private final ListClosuresUseCase listClosures;
    private final ListRecurringClosuresUseCase listRecurringClosures;

    CatalogController(ListCatalogUseCase listCatalog, ListClosuresUseCase listClosures,
                      ListRecurringClosuresUseCase listRecurringClosures) {
        this.listCatalog = listCatalog;
        this.listClosures = listClosures;
        this.listRecurringClosures = listRecurringClosures;
    }

    @GetMapping("/locations/{locationId}/recurring-closures")
    List<RecurringClosureDto> recurringClosures(@PathVariable long locationId) {
        return listRecurringClosures.execute(locationId).stream()
                .map(c -> new RecurringClosureDto(c.days().stream().sorted().toList(), c.start().toString(),
                        c.end().toString(), c.validFrom(), c.validUntil(), c.reason())).toList();
    }

    @GetMapping("/locations/{locationId}/closures")
    List<ClosureDto> closures(@PathVariable long locationId) {
        return listClosures.execute(locationId).stream()
                .map(c -> new ClosureDto(c.interval().start(), c.interval().end(), c.reason())).toList();
    }

    @GetMapping
    List<LocationDto> list() {
        return listCatalog.execute().stream().map(LocationDto::from).toList();
    }
}
