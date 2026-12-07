package br.com.meucaixa.config;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

/**
 * Relógio parado em 10/11/2026, 14h (São Paulo). Com ele, os testes de
 * integração não dependem do dia nem da hora em que rodam (ex.: o limite
 * noturno do Pix não atrapalha um teste rodado às 23h).
 */
@TestConfiguration
public class RelogioDeTeste {

    public static final Instant AGORA = Instant.parse("2026-11-10T17:00:00Z");

    @Bean
    @Primary
    public Clock relogioFixo() {
        return Clock.fixed(AGORA, ZoneId.of("America/Sao_Paulo"));
    }
}
