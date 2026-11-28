package dev.marciowsz.portaria.comum;

import java.math.BigDecimal;
import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Configurações próprias da aplicação (prefixo {@code portaria} no application.yml). */
@ConfigurationProperties("portaria")
public record PortariaProperties(Jwt jwt, Camera camera, Admin admin, Regra regra) {

    public record Jwt(String segredo, Duration validade) {}

    public record Camera(String apiKey) {}

    public record Admin(String usuario, String senha) {}

    public record Regra(BigDecimal confiancaMinima) {}
}
