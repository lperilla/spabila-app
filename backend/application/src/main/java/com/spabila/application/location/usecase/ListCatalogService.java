package com.spabila.application.location.usecase;

import com.spabila.domain.availability.model.LocationSchedule;
import com.spabila.domain.location.model.CatalogLocation;
import com.spabila.domain.location.model.OpeningSlot;
import com.spabila.domain.location.port.in.ListCatalogUseCase;
import com.spabila.domain.location.port.out.LocationPort;
import com.spabila.domain.location.port.out.OpeningHoursPort;
import com.spabila.domain.space.model.Space;
import com.spabila.domain.space.port.out.SpacePort;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class ListCatalogService implements ListCatalogUseCase {

    private final LocationPort locations;
    private final SpacePort spaces;
    private final OpeningHoursPort hours;

    public ListCatalogService(LocationPort locations, SpacePort spaces, OpeningHoursPort hours) {
        this.locations = locations;
        this.spaces = spaces;
        this.hours = hours;
    }

    @Override
    public List<CatalogLocation> execute() {
        Map<Long, List<Space>> spacesByLocation = spaces.findAllActive().stream()
                .collect(Collectors.groupingBy(Space::locationId));
        Map<Long, List<OpeningSlot>> hoursByLocation = hours.findAll();
        return locations.findAllActive().stream()
                .map(l -> new CatalogLocation(l,
                        spacesByLocation.getOrDefault(l.id(), List.of()).stream()
                                .sorted(Comparator.comparing(Space::name, String.CASE_INSENSITIVE_ORDER)).toList(),
                        LocationSchedule.normalize(hoursByLocation.getOrDefault(l.id(), List.of()))))
                .toList();
    }
}
