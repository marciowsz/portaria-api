package dev.marciowsz.portaria.seguranca;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;

import dev.marciowsz.portaria.passagem.PassagemDtos.EventoPlaca;
import dev.marciowsz.portaria.passagem.PassagemService;
import dev.marciowsz.portaria.veiculo.VeiculoService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Só no perfil "demo" (a versão online): cria um operador público e alguns dados de exemplo,
 * para quem abrir o Swagger conseguir testar na hora. O banco é em memória e volta a este estado a cada reinício.
 */
@Component
@Profile("demo")
@Order(2)
class DadosDemo implements ApplicationRunner {

    static final String USUARIO_DEMO = "demo";
    static final String SENHA_DEMO = "demo12345";

    private static final Logger log = LoggerFactory.getLogger(DadosDemo.class);

    private final OperadorRepository operadores;
    private final PasswordEncoder senhas;
    private final VeiculoService veiculos;
    private final PassagemService passagens;

    DadosDemo(OperadorRepository operadores, PasswordEncoder senhas, VeiculoService veiculos, PassagemService passagens) {
        this.operadores = operadores;
        this.senhas = senhas;
        this.veiculos = veiculos;
        this.passagens = passagens;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (operadores.findByUsuario(USUARIO_DEMO).isPresent()) {
            return;
        }
        operadores.save(new Operador(USUARIO_DEMO, senhas.encode(SENHA_DEMO), "Operador de demonstração", Papel.OPERADOR));

        veiculos.cadastrar("ABC1D23", "Caminhão basculante 07", "demo");
        veiculos.cadastrar("OIX3C12", "Ford Fiesta da diretoria", "demo");
        veiculos.cadastrar("UJV4A14", "Moto do vigia", "demo");
        veiculos.cadastrar("QRS2E45", "Caminhão terceirizado", "demo");
        veiculos.bloquear("QRS2E45", "Contrato encerrado", "demo");

        OffsetDateTime base = OffsetDateTime.now(ZoneOffset.ofHours(-3)).truncatedTo(ChronoUnit.MINUTES).minusHours(2);
        evento("ABC1D23", "0.94", base, "auto");                     // liberado
        evento("PIX0B14", "0.62", base.plusMinutes(12), "auto");      // confiança baixa: conferência
        evento("XYZ9A88", "0.95", base.plusMinutes(25), "auto");      // não cadastrado: conferência
        evento("QRS2E45", "0.97", base.plusMinutes(40), "auto");      // bloqueado: negado
        evento("UJV4A14", "0.91", base.plusMinutes(55), "conferencia"); // leitor pediu conferência
        log.info("Dados de demonstração criados. Operador: {} / {}", USUARIO_DEMO, SENHA_DEMO);
    }

    private void evento(String placa, String confianca, OffsetDateTime horario, String status) {
        passagens.receber(new EventoPlaca(placa, new BigDecimal(confianca), horario,
                "frames/demo.jpg", "recortes/demo.jpg", status, "portaria-1"));
    }
}
