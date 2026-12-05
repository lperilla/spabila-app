package com.spabila.domain.space.port.in;

import com.spabila.domain.space.model.Space;

import java.util.List;

public interface ListSpacesUseCase {

    /** Todos los espacios, activos o no. */
    List<Space> execute();
}
