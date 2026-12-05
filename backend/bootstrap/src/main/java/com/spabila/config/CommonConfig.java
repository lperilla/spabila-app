package com.spabila.config;

import com.spabila.domain.booking.service.BookingPolicy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
class CommonConfig {

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    BookingPolicy bookingPolicy() {
        return new BookingPolicy();
    }
}
