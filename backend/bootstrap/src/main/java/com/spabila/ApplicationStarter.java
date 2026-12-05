package com.spabila;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

// La autenticación es un caso de uso propio: se desactiva el usuario/contraseña generado por Spring Security.
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class ApplicationStarter {

    public static void main(String[] args) {
        SpringApplication.run(ApplicationStarter.class, args);
    }
}
