package com.spabila.captcha.turnstile;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class TurnstileCaptchaAdapterTest {

    private HttpServer server;
    private final AtomicReference<String> receivedBody = new AtomicReference<>();
    private volatile int status = 200;
    private volatile String reply = "{\"success\":true}";

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/siteverify", exchange -> {
            receivedBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] bytes = reply.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    private TurnstileCaptchaAdapter adapter(String siteKey, String secret) {
        return new TurnstileCaptchaAdapter(siteKey, secret,
                URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/siteverify"));
    }

    @Test
    void isDisabledWithoutBothKeys() {
        assertThat(adapter("", "").enabled()).isFalse();
        assertThat(adapter("clave-publica", "").enabled()).isFalse();
        assertThat(adapter("", "secreta").enabled()).isFalse();
        assertThat(adapter("clave-publica", "secreta").siteKey()).contains("clave-publica");
    }

    @Test
    void acceptsTokenWhenCloudflareSaysSuccess() {
        assertThat(adapter("pub", "secreta").verify("token-bueno")).isTrue();
        assertThat(receivedBody.get()).contains("secret=secreta").contains("response=token-bueno");
    }

    @Test
    void rejectsTokenWhenCloudflareSaysFailure() {
        reply = "{\"success\":false,\"error-codes\":[\"invalid-input-response\"]}";
        assertThat(adapter("pub", "secreta").verify("token-malo")).isFalse();
    }

    @Test
    void failsClosedWhenCloudflareErrors() {
        status = 500;
        assertThat(adapter("pub", "secreta").verify("token")).isFalse();
        status = 200;
        reply = "no es json";
        assertThat(adapter("pub", "secreta").verify("token")).isFalse();
    }

    @Test
    void failsClosedWhenCloudflareIsUnreachable() {
        var unreachable = new TurnstileCaptchaAdapter("pub", "secreta", URI.create("http://127.0.0.1:1/siteverify"));
        assertThat(unreachable.verify("token")).isFalse();
    }

    @Test
    void rejectsMissingOrOversizedTokenWithoutCallingCloudflare() {
        var adapter = adapter("pub", "secreta");
        assertThat(adapter.verify(null)).isFalse();
        assertThat(adapter.verify("  ")).isFalse();
        assertThat(adapter.verify("x".repeat(2049))).isFalse();
        assertThat(receivedBody.get()).isNull();
    }
}
