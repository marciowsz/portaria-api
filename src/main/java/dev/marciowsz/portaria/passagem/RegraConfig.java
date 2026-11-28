package dev.marciowsz.portaria.passagem;

import dev.marciowsz.portaria.comum.PortariaProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class RegraConfig {

    @Bean
    RegraDeDecisao regraDeDecisao(PortariaProperties propriedades) {
        return new RegraDeDecisao(propriedades.regra().confiancaMinima());
    }
}
