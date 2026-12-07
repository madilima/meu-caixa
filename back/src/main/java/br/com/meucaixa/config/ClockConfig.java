package br.com.meucaixa.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

/**
 * Relógio da aplicação. Os services usam LocalDateTime.now(clock) em vez de
 * LocalDateTime.now(): o "agora" fica no fuso do banco, independente do
 * servidor, e pode ser trocado por um relógio fixo nos testes.
 */
@Configuration
public class ClockConfig {

    @Bean
    public Clock clock(@Value("${app.fuso-horario}") String fusoHorario) {
        return Clock.system(ZoneId.of(fusoHorario));
    }
}
