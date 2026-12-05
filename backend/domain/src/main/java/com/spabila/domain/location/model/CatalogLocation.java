package com.spabila.domain.location.model;

import com.spabila.domain.space.model.Space;

import java.util.List;

/** Vista de lectura: un lugar activo con sus espacios activos y su horario semanal. */
public record CatalogLocation(Location location, List<Space> spaces, List<OpeningSlot> openingHours) {
}
