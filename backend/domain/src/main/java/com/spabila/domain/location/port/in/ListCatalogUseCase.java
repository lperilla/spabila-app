package com.spabila.domain.location.port.in;

import com.spabila.domain.location.model.CatalogLocation;

import java.util.List;

public interface ListCatalogUseCase {

    /** Lugares activos con sus espacios activos y su horario semanal. */
    List<CatalogLocation> execute();
}
