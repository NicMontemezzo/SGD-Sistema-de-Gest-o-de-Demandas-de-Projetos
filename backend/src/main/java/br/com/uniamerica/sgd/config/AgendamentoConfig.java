package br.com.uniamerica.sgd.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.time.Clock;

/**
 * Liga as tarefas agendadas (expiração do prazo dos grupos) e fornece o relógio do sistema.
 * O {@link Clock} é um bean para os testes poderem usar um horário fixo.
 */
@Configuration
@EnableScheduling
public class AgendamentoConfig {

    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }
}
