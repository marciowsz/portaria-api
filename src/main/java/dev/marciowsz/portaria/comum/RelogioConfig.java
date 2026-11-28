package dev.marciowsz.portaria.comum;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Um único relógio injetável deixa os horários previsíveis nos testes. */
@Configuration
class RelogioConfig {

    @Bean
    Clock relogio() {
        return Clock.systemUTC();
    }
}
