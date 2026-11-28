package dev.marciowsz.portaria.passagem;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;

import dev.marciowsz.portaria.comum.Placa;
import dev.marciowsz.portaria.veiculo.Veiculo;

/**
 * A regra de negócio da portaria, sem banco e sem Spring, para ser testada isoladamente.
 *
 * <p>A ordem importa: primeiro se a leitura é confiável, depois o que o cadastro diz.
 * Uma leitura duvidosa de um veículo bloqueado vai para conferência, e não para "negado",
 * porque ainda não sabemos se é mesmo aquele veículo.
 */
public final class RegraDeDecisao {

    public record Resultado(Decisao decisao, String motivo) {}

    private final BigDecimal confiancaMinima;

    public RegraDeDecisao(BigDecimal confiancaMinima) {
        this.confiancaMinima = confiancaMinima.setScale(2, RoundingMode.HALF_UP);
    }

    public Resultado avaliar(String placa, BigDecimal confianca, StatusPipeline statusPipeline,
                             Optional<Veiculo> veiculo) {
        if (!Placa.valida(placa)) {
            return new Resultado(Decisao.CONFERENCIA, "Placa fora do padrão brasileiro.");
        }
        if (confianca.compareTo(confiancaMinima) < 0) {
            return new Resultado(Decisao.CONFERENCIA,
                    "Confiança " + confianca.toPlainString() + " abaixo do mínimo " + confiancaMinima.toPlainString() + ".");
        }
        if (statusPipeline == StatusPipeline.CONFERENCIA) {
            return new Resultado(Decisao.CONFERENCIA, "O leitor de placas pediu conferência (leitura instável).");
        }
        return decidirPeloCadastro(veiculo);
    }

    /** Usada também quando um operador corrige a placa: a leitura humana já é confiável. */
    public Resultado decidirPeloCadastro(Optional<Veiculo> veiculo) {
        if (veiculo.isEmpty()) {
            return new Resultado(Decisao.CONFERENCIA, "Veículo não cadastrado.");
        }
        if (veiculo.get().bloqueado()) {
            return new Resultado(Decisao.NEGADO, "Veículo bloqueado: " + veiculo.get().getMotivoBloqueio());
        }
        return new Resultado(Decisao.LIBERADO, "Veículo cadastrado e leitura confiável.");
    }
}
