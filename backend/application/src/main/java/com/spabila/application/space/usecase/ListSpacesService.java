package com.spabila.application.space.usecase;

import com.spabila.domain.space.model.Space;
import com.spabila.domain.space.port.in.ListSpacesUseCase;
import com.spabila.domain.space.port.out.SpacePort;

import java.util.List;

public class ListSpacesService implements ListSpacesUseCase {

    private final SpacePort spaces;

    public ListSpacesService(SpacePort spaces) {
        this.spaces = spaces;
    }

    @Override
    public List<Space> execute() {
        return spaces.findAll();
    }
}
