package com.spabila.captcha.turnstile;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import com.spabila.domain.user.port.out.CaptchaPort;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Optional;

/**
 * Captcha con Cloudflare Turnstile. El navegador resuelve el widget y entrega un token de un solo uso; aquí se
 * valida contra {@code siteverify} con la clave secreta, que nunca sale del servidor. Activado solo con la clave
 * pública y la secreta; sin ellas no se pide captcha. Si Cloudflare no responde, se rechaza (falla cerrado).
 */
@Component
class TurnstileCaptchaAdapter implements CaptchaPort {

    static final URI SITEVERIFY = URI.create("https://challenges.cloudflare.com/turnstile/v0/siteverify");
    /** Los tokens reales miden unos cientos de caracteres; Cloudflare admite hasta 2048. */
    private static final int MAX_TOKEN_LENGTH = 2048;
    private static final Duration TIMEOUT = Duration.ofSeconds(10);
    private static final Logger log = LoggerFactory.getLogger(TurnstileCaptchaAdapter.class);

    private final ObjectMapper json = new ObjectMapper();
    private final String siteKey;
    private final String secret;
    private final URI endpoint;
    private final HttpClient client;

    @Autowired
    TurnstileCaptchaAdapter(@Value("${spabila.captcha.turnstile.site-key:}") String siteKey,
                            @Value("${spabila.captcha.turnstile.secret:}") String secret) {
        this(siteKey, secret, SITEVERIFY);
    }

    TurnstileCaptchaAdapter(String siteKey, String secret, URI endpoint) {
        this.siteKey = siteKey == null ? "" : siteKey.trim();
        this.secret = secret == null ? "" : secret.trim();
        this.endpoint = endpoint;
        this.client = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();
        if (this.siteKey.isEmpty() != this.secret.isEmpty()) {
            log.warn("Captcha desactivado: hacen falta la clave pública y la secreta de Turnstile a la vez");
        }
    }

    @Override
    public Optional<String> siteKey() {
        return siteKey.isEmpty() || secret.isEmpty() ? Optional.empty() : Optional.of(siteKey);
    }

    @Override
    public boolean verify(String token) {
        if (token == null || token.isBlank() || token.length() > MAX_TOKEN_LENGTH || siteKey().isEmpty()) {
            return false;
        }
        String body = "secret=" + URLEncoder.encode(secret, StandardCharsets.UTF_8)
                + "&response=" + URLEncoder.encode(token, StandardCharsets.UTF_8);
        HttpRequest request = HttpRequest.newBuilder(endpoint)
                .timeout(TIMEOUT)
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        try {
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                log.warn("Turnstile respondió con el estado {}", response.statusCode());
                return false;
            }
            JsonNode result = json.readTree(response.body());
            if (!result.path("success").asBoolean(false)) {
                // Los códigos de error (p. ej. invalid-input-secret) ayudan a diagnosticar y no llevan datos personales.
                log.info("Captcha rechazado: {}", result.path("error-codes"));
                return false;
            }
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        } catch (IOException e) {
            log.warn("No se pudo contactar con Turnstile: {}", e.getClass().getSimpleName());
            return false;
        }
    }
}
