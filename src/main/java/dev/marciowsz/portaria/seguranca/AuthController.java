package dev.marciowsz.portaria.seguranca;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

import dev.marciowsz.portaria.comum.PortariaProperties;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@Tag(name = "Autenticação")
class AuthController {

    record Login(@NotBlank String usuario, @NotBlank String senha) {}

    record Token(String token, String tipo, Instant expiraEm, Papel papel) {}

    private final OperadorRepository operadores;
    private final PasswordEncoder senhas;
    private final JwtEncoder jwt;
    private final PortariaProperties propriedades;
    private final Clock relogio;
    /** Hash de uma senha qualquer, para gastar o mesmo tempo quando o usuário não existe. */
    private final String hashFalso;

    AuthController(OperadorRepository operadores, PasswordEncoder senhas, JwtEncoder jwt,
                   PortariaProperties propriedades, Clock relogio) {
        this.operadores = operadores;
        this.senhas = senhas;
        this.jwt = jwt;
        this.propriedades = propriedades;
        this.relogio = relogio;
        this.hashFalso = senhas.encode("usuario-inexistente");
    }

    @PostMapping("/auth/login")
    @Operation(summary = "Troca usuário e senha de um operador por um token JWT")
    Token login(@Valid @RequestBody Login corpo) {
        var operador = operadores.findByUsuario(corpo.usuario().trim());
        String hash = operador.map(Operador::getSenhaHash).orElse(hashFalso);
        if (!senhas.matches(corpo.senha(), hash) || operador.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuário ou senha incorretos.");
        }
        Operador o = operador.get();
        Instant agora = relogio.instant();
        Instant expira = agora.plus(propriedades.jwt().validade());
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("portaria-api")
                .subject(o.getUsuario())
                .issuedAt(agora)
                .expiresAt(expira)
                .claim("nome", o.getNome())
                .claim("papeis", List.of(o.getPapel().name()))
                .build();
        String token = jwt.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
        return new Token(token, "Bearer", expira, o.getPapel());
    }
}
