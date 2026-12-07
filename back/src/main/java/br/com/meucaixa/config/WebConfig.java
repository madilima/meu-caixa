package br.com.meucaixa.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Libera o front (outra origem) para chamar a API. Fica num lugar só, em vez de
 * um @CrossOrigin por controller, e a origem vem do application.yaml.
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Value("${app.cors.origens-permitidas}")
    private String[] origensPermitidas;

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOrigins(origensPermitidas)
                .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE");
    }
}
