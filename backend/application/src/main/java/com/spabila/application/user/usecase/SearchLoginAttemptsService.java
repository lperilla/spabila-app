package com.spabila.application.user.usecase;

import com.spabila.domain.shared.vo.PageResult;
import com.spabila.domain.user.model.LoginAttemptSearchCriteria;
import com.spabila.domain.user.model.LoginAttemptStatus;
import com.spabila.domain.user.port.in.SearchLoginAttemptsUseCase;
import com.spabila.domain.user.port.out.LoginAttemptPort;

import java.time.Clock;
import java.time.Instant;

public class SearchLoginAttemptsService implements SearchLoginAttemptsUseCase {

    private final LoginAttemptPort attempts;
    private final Clock clock;

    public SearchLoginAttemptsService(LoginAttemptPort attempts, Clock clock) {
        this.attempts = attempts;
        this.clock = clock;
    }

    @Override
    public PageResult<LoginAttemptStatus> execute(LoginAttemptSearchCriteria criteria) {
        Instant now = clock.instant();
        return attempts.search(criteria, now).map(a -> LoginAttemptStatus.of(a, now));
    }
}
