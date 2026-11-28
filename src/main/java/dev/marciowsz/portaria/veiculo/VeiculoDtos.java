package dev.marciowsz.portaria.veiculo;

import java.time.Instant;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class VeiculoDtos {

    private VeiculoDtos() {}

    public record NovoVeiculo(
            @NotBlank(message = "informe a placa") String placa,
            @NotBlank(message = "informe a descrição") @Size(max = 120) String descricao) {}

    public record AlteracaoVeiculo(
            @NotBlank(message = "informe a descrição") @Size(max = 120) String descricao) {}

    public record Bloqueio(
            @NotBlank(message = "informe o motivo do bloqueio") @Size(max = 200) String motivo) {}

    public record VeiculoResponse(String placa, String descricao, Situacao situacao, String motivoBloqueio,
                                  Instant criadoEm, Instant atualizadoEm) {

        static VeiculoResponse de(Veiculo v) {
            return new VeiculoResponse(v.getPlaca(), v.getDescricao(), v.getSituacao(), v.getMotivoBloqueio(),
                    v.getCriadoEm(), v.getAtualizadoEm());
        }
    }
}
