package dev.marciowsz.portaria.seguranca;

import java.io.IOException;
import java.time.Clock;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import dev.marciowsz.portaria.passagem.PassagemRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Profile;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Só no perfil "demo": a chave da câmera e o login de demonstração são públicos, então limitamos o volume
 * para ninguém encher o banco em memória nem ocupar a CPU com BCrypt.
 * <ul>
 *   <li>Por IP, por minuto: 30 envios em /eventos e 10 tentativas em /auth/login.</li>
 *   <li>Teto global de passagens até o reset de hora em hora.</li>
 * </ul>
 */
@Component
@Profile("demo")
@Order(Ordered.HIGHEST_PRECEDENCE)
class LimiteDemo extends OncePerRequestFilter {

    static final int EVENTOS_POR_MINUTO = 30;
    static final int LOGINS_POR_MINUTO = 10;
    static final long TETO_PASSAGENS = 2_000;

    private record Janela(long minuto, int contagem) {}

    private final Map<String, Janela> janelas = new ConcurrentHashMap<>();
    private final PassagemRepository passagens;
    private final Clock relogio;

    LimiteDemo(PassagemRepository passagens, Clock relogio) {
        this.passagens = passagens;
        this.relogio = relogio;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        if ("POST".equals(req.getMethod())) {
            String caminho = req.getRequestURI();
            if (caminho.startsWith("/eventos")) {
                if (!permitir("eventos", ip(req), EVENTOS_POR_MINUTO)) {
                    recusar(res, 429, "Limite da demo: até " + EVENTOS_POR_MINUTO + " eventos por minuto.");
                    return;
                }
                if (passagens.count() >= TETO_PASSAGENS) {
                    recusar(res, 503, "A demo atingiu o limite de passagens. Os dados são recriados a cada hora.");
                    return;
                }
            } else if (caminho.equals("/auth/login") && !permitir("login", ip(req), LOGINS_POR_MINUTO)) {
                recusar(res, 429, "Limite da demo: até " + LOGINS_POR_MINUTO + " tentativas de login por minuto.");
                return;
            }
        }
        chain.doFilter(req, res);
    }

    private boolean permitir(String rota, String ip, int limite) {
        long minuto = relogio.millis() / 60_000;
        if (janelas.size() > 10_000) {
            janelas.entrySet().removeIf(e -> e.getValue().minuto() < minuto);
        }
        Janela j = janelas.merge(rota + "|" + ip, new Janela(minuto, 1),
                (atual, nova) -> atual.minuto() == minuto ? new Janela(minuto, atual.contagem() + 1) : nova);
        return j.contagem() <= limite;
    }

    /** No Render a requisição chega por um proxy: o IP do visitante é o primeiro de X-Forwarded-For. */
    private static String ip(HttpServletRequest req) {
        String encaminhado = req.getHeader("X-Forwarded-For");
        return encaminhado != null && !encaminhado.isBlank() ? encaminhado.split(",")[0].trim() : req.getRemoteAddr();
    }

    private static void recusar(HttpServletResponse res, int status, String detalhe) throws IOException {
        res.setStatus(status);
        res.setContentType("application/problem+json;charset=UTF-8");
        res.getWriter().write("{\"status\":" + status + ",\"title\":\"Limite da demonstração\",\"detail\":\"" + detalhe + "\"}");
    }
}
