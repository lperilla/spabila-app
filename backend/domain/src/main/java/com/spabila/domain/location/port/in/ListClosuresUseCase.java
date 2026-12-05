package com.spabila.domain.location.port.in;

import com.spabila.domain.location.model.Closure;

import java.util.List;

public interface ListClosuresUseCase {

    List<Closure> execute(long locationId);
}
