package com.spabila.application.user.usecase;

import com.spabila.domain.user.model.LoginAttemptSearchCriteria;
import com.spabila.domain.user.port.in.DeleteLoginAttemptsUseCase;
import com.spabila.domain.user.port.out.LoginAttemptPort;

import java.time.Clock;

public class DeleteLoginAttemptsService implements DeleteLoginAttemptsUseCase {

    private final LoginAttemptPort attempts;
    private final Clock clock;

    public DeleteLoginAttemptsService(LoginAttemptPort attempts, Clock clock) {
        this.attempts = attempts;
        this.clock = clock;
    }

    @Override
    public int execute(LoginAttemptSearchCriteria criteria) {
        return attempts.deleteMatching(criteria, clock.instant());
    }
}
