package com.spabila.application.user.usecase;

import com.spabila.domain.user.port.in.GetCaptchaConfigUseCase;
import com.spabila.domain.user.port.out.CaptchaPort;

import java.util.Optional;

public class GetCaptchaConfigService implements GetCaptchaConfigUseCase {

    private final CaptchaPort captcha;

    public GetCaptchaConfigService(CaptchaPort captcha) {
        this.captcha = captcha;
    }

    @Override
    public Optional<String> execute() {
        return captcha.siteKey();
    }
}
