package br.com.uniamerica.sgd.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.time.Clock;

/** Liga o @Scheduled e fornece o relógio (fixo nos testes). */
@Configuration
@EnableScheduling
public class AgendamentoConfig {

    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }
}
