package dev.marciowsz.portaria.passagem;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

import dev.marciowsz.portaria.veiculo.Veiculo;
import org.junit.jupiter.api.Test;

class RegraDeDecisaoTest {

    private final RegraDeDecisao regra = new RegraDeDecisao(new BigDecimal("0.70"));

    private static Optional<Veiculo> ativo() {
        return Optional.of(new Veiculo("ABC1D23", "Caminhão da frota", Instant.EPOCH));
    }

    private static Optional<Veiculo> bloqueado() {
        Veiculo v = new Veiculo("ABC1D23", "Caminhão da frota", Instant.EPOCH);
        v.bloquear("Contrato encerrado", Instant.EPOCH);
        return Optional.of(v);
    }

    private RegraDeDecisao.Resultado avaliar(String placa, String confianca, StatusPipeline status,
                                             Optional<Veiculo> veiculo) {
        return regra.avaliar(placa, new BigDecimal(confianca), status, veiculo);
    }

    @Test
    void liberaVeiculoCadastradoComLeituraConfiavel() {
        assertThat(avaliar("ABC1D23", "0.91", StatusPipeline.AUTO, ativo()).decisao()).isEqualTo(Decisao.LIBERADO);
    }

    @Test
    void confiancaExatamenteNoMinimoEhAceita() {
        assertThat(avaliar("ABC1D23", "0.70", StatusPipeline.AUTO, ativo()).decisao()).isEqualTo(Decisao.LIBERADO);
    }

    @Test
    void confiancaAbaixoDoMinimoVaiParaConferenciaMesmoCadastrado() {
        var r = avaliar("ABC1D23", "0.69", StatusPipeline.AUTO, ativo());
        assertThat(r.decisao()).isEqualTo(Decisao.CONFERENCIA);
        assertThat(r.motivo()).contains("0.69");
    }

    @Test
    void placaComMenosDeSeteCaracteresNuncaEhAceita() {
        assertThat(avaliar("ABC1D2", "0.99", StatusPipeline.AUTO, ativo()).decisao()).isEqualTo(Decisao.CONFERENCIA);
    }

    @Test
    void placaForaDoPadraoVaiParaConferencia() {
        assertThat(avaliar("1BC1D23", "0.99", StatusPipeline.AUTO, ativo()).decisao()).isEqualTo(Decisao.CONFERENCIA);
    }

    @Test
    void respeitaQuandoOLeitorPedeConferencia() {
        assertThat(avaliar("ABC1D23", "0.99", StatusPipeline.CONFERENCIA, ativo()).decisao())
                .isEqualTo(Decisao.CONFERENCIA);
    }

    @Test
    void veiculoNaoCadastradoVaiParaConferencia() {
        var r = avaliar("ABC1D23", "0.99", StatusPipeline.AUTO, Optional.empty());
        assertThat(r.decisao()).isEqualTo(Decisao.CONFERENCIA);
        assertThat(r.motivo()).isEqualTo("Veículo não cadastrado.");
    }

    @Test
    void negaVeiculoBloqueado() {
        var r = avaliar("ABC1D23", "0.99", StatusPipeline.AUTO, bloqueado());
        assertThat(r.decisao()).isEqualTo(Decisao.NEGADO);
        assertThat(r.motivo()).contains("Contrato encerrado");
    }

    @Test
    void leituraDuvidosaDeVeiculoBloqueadoNaoNegaSemConferir() {
        // ainda não sabemos se é mesmo o veículo bloqueado
        assertThat(avaliar("ABC1D23", "0.40", StatusPipeline.AUTO, bloqueado()).decisao())
                .isEqualTo(Decisao.CONFERENCIA);
    }
}
