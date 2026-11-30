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
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Só no perfil "demo" (a versão online): cria operadores públicos e dados de exemplo para quem abrir o Swagger
 * testar na hora. O banco é em memória e os dados voltam ao estado inicial a cada hora, para cada visitante
 * encontrar a fila de conferência com pendências e para o banco não crescer sem limite.
 */
@Component
@Profile("demo")
@EnableScheduling
@Order(2)
class DadosDemo implements ApplicationRunner {

    static final String SENHA_DEMO = "demo12345";

    private static final Logger log = LoggerFactory.getLogger(DadosDemo.class);

    private final OperadorRepository operadores;
    private final PasswordEncoder senhas;
    private final VeiculoService veiculos;
    private final PassagemService passagens;
    private final JdbcTemplate jdbc;

    DadosDemo(OperadorRepository operadores, PasswordEncoder senhas, VeiculoService veiculos,
              PassagemService passagens, JdbcTemplate jdbc) {
        this.operadores = operadores;
        this.senhas = senhas;
        this.veiculos = veiculos;
        this.passagens = passagens;
        this.jdbc = jdbc;
    }

    @Override
    public void run(ApplicationArguments args) {
        operador("demo", "Operador de demonstração", Papel.OPERADOR);
        operador("demoadmin", "Administrador de demonstração", Papel.ADMIN);
        recriar();
    }

    /** De hora em hora: apaga passagens, veículos e histórico e recria o exemplo. Os operadores ficam. */
    @Scheduled(cron = "0 0 * * * *")
    @Transactional
    public void recriar() {
        jdbc.update("delete from registro_auditoria");
        jdbc.update("delete from passagem");
        jdbc.update("delete from veiculo");

        veiculos.cadastrar("ABC1D23", "Caminhão basculante 07", "demo");
        veiculos.cadastrar("OIX3C12", "Ford Fiesta da diretoria", "demo");
        veiculos.cadastrar("UJV4A14", "Moto do vigia", "demo");
        veiculos.cadastrar("QRS2E45", "Caminhão terceirizado", "demo");
        veiculos.bloquear("QRS2E45", "Contrato encerrado", "demo");

        OffsetDateTime base = OffsetDateTime.now(ZoneOffset.ofHours(-3)).truncatedTo(ChronoUnit.MINUTES).minusHours(2);
        evento("ABC1D23", "0.94", base, "auto");                         // liberado
        evento("PIX0B14", "0.62", base.plusMinutes(12), "auto");          // confiança baixa: conferência
        evento("XYZ9A88", "0.95", base.plusMinutes(25), "auto");          // não cadastrado: conferência
        evento("QRS2E45", "0.97", base.plusMinutes(40), "auto");          // bloqueado: negado
        evento("UJV4A14", "0.91", base.plusMinutes(55), "conferencia");   // leitor pediu conferência
        log.info("Dados de demonstração recriados.");
    }

    private void operador(String usuario, String nome, Papel papel) {
        if (operadores.findByUsuario(usuario).isEmpty()) {
            operadores.save(new Operador(usuario, senhas.encode(SENHA_DEMO), nome, papel));
        }
    }

    private void evento(String placa, String confianca, OffsetDateTime horario, String status) {
        passagens.receber(new EventoPlaca(placa, new BigDecimal(confianca), horario,
                "frames/demo.jpg", "recortes/demo.jpg", status, "portaria-1"));
    }
}
