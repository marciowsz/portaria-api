package dev.marciowsz.portaria.seguranca;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/** Autentica a câmera pelo cabeçalho {@code X-API-Key}. Sem chave válida, a requisição segue anônima e é barrada. */
class ApiKeyFilter extends OncePerRequestFilter {

    static final String CABECALHO = "X-API-Key";

    private final byte[] chaveEsperada;

    ApiKeyFilter(String chaveEsperada) {
        this.chaveEsperada = chaveEsperada.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        String recebida = req.getHeader(CABECALHO);
        // comparação em tempo constante: não revela quantos caracteres batem
        if (recebida != null && MessageDigest.isEqual(chaveEsperada, recebida.getBytes(StandardCharsets.UTF_8))) {
            var auth = new UsernamePasswordAuthenticationToken("camera", null,
                    List.of(new SimpleGrantedAuthority("ROLE_CAMERA")));
            SecurityContextHolder.getContext().setAuthentication(auth);
        }
        chain.doFilter(req, res);
    }
}
