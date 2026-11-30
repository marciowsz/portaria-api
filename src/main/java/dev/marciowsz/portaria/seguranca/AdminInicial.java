package dev.marciowsz.portaria.seguranca;

import dev.marciowsz.portaria.comum.PortariaProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Cria o primeiro ADMIN a partir de ADMIN_USUARIO e ADMIN_SENHA, só se ainda não houver nenhum operador. */
@Component
@Order(1)
class AdminInicial implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminInicial.class);

    private final OperadorRepository operadores;
    private final PasswordEncoder senhas;
    private final PortariaProperties propriedades;

    AdminInicial(OperadorRepository operadores, PasswordEncoder senhas, PortariaProperties propriedades) {
        this.operadores = operadores;
        this.senhas = senhas;
        this.propriedades = propriedades;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        var admin = propriedades.admin();
        if (operadores.count() > 0 || admin.usuario() == null || admin.usuario().isBlank()) {
            return;
        }
        if (admin.senha() == null || admin.senha().length() < 8) {
            throw new IllegalStateException("ADMIN_SENHA precisa ter pelo menos 8 caracteres.");
        }
        operadores.save(new Operador(admin.usuario(), senhas.encode(admin.senha()), "Administrador", Papel.ADMIN));
        log.info("Operador administrador '{}' criado.", admin.usuario());
    }
}
