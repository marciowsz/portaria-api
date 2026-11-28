package dev.marciowsz.portaria.seguranca;

import java.nio.charset.StandardCharsets;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import dev.marciowsz.portaria.comum.PortariaProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;

@Configuration
class SegurancaConfig {

    private final PortariaProperties propriedades;

    SegurancaConfig(PortariaProperties propriedades) {
        this.propriedades = propriedades;
        exigir(propriedades.jwt().segredo(), 32, "JWT_SEGREDO");
        exigir(propriedades.camera().apiKey(), 12, "CAMERA_API_KEY");
    }

    /** Falha logo na subida se um segredo estiver faltando: melhor do que descobrir em produção. */
    private static void exigir(String valor, int tamanhoMinimo, String variavel) {
        if (valor == null || valor.getBytes(StandardCharsets.UTF_8).length < tamanhoMinimo) {
            throw new IllegalStateException(
                    "Defina a variável de ambiente " + variavel + " com pelo menos " + tamanhoMinimo + " caracteres.");
        }
    }

    /** Cadeia da câmera: só /eventos, autenticada por chave de API. */
    @Bean
    @Order(1)
    SecurityFilterChain cadeiaCamera(HttpSecurity http) throws Exception {
        return http
                .securityMatcher("/eventos/**")
                .csrf(c -> c.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .addFilterBefore(new ApiKeyFilter(propriedades.camera().apiKey()), AnonymousAuthenticationFilter.class)
                .authorizeHttpRequests(a -> a.anyRequest().hasRole("CAMERA"))
                .exceptionHandling(e -> e.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                .build();
    }

    /** Cadeia dos operadores: JWT emitido por /auth/login. */
    @Bean
    @Order(2)
    SecurityFilterChain cadeiaOperadores(HttpSecurity http) throws Exception {
        return http
                .csrf(c -> c.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a
                        .requestMatchers(HttpMethod.POST, "/auth/login").permitAll()
                        .requestMatchers("/actuator/health/**", "/swagger-ui.html", "/swagger-ui/**",
                                "/v3/api-docs/**", "/error").permitAll()
                        .requestMatchers(HttpMethod.GET, "/veiculos/**").hasAnyRole("OPERADOR", "ADMIN")
                        .requestMatchers("/veiculos/**").hasRole("ADMIN")
                        .anyRequest().hasAnyRole("OPERADOR", "ADMIN"))
                .oauth2ResourceServer(o -> o.jwt(j -> j.jwtAuthenticationConverter(conversorDePapeis())))
                .build();
    }

    private static JwtAuthenticationConverter conversorDePapeis() {
        var papeis = new JwtGrantedAuthoritiesConverter();
        papeis.setAuthoritiesClaimName("papeis");
        papeis.setAuthorityPrefix("ROLE_");
        var conversor = new JwtAuthenticationConverter();
        conversor.setJwtGrantedAuthoritiesConverter(papeis);
        return conversor;
    }

    private SecretKey chave() {
        return new SecretKeySpec(propriedades.jwt().segredo().getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }

    @Bean
    JwtEncoder jwtEncoder() {
        return new NimbusJwtEncoder(new ImmutableSecret<>(chave()));
    }

    @Bean
    JwtDecoder jwtDecoder() {
        return NimbusJwtDecoder.withSecretKey(chave()).macAlgorithm(MacAlgorithm.HS256).build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
