package com.spabila.domain.space.port.in;

import com.spabila.domain.space.model.Space;

public interface ActivateSpaceUseCase {

    Space execute(long spaceId);
}
