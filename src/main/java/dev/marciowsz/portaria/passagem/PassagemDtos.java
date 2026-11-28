package dev.marciowsz.portaria.passagem;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.OffsetDateTime;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class PassagemDtos {

    private PassagemDtos() {}

    /**
     * O evento que o leitor de placas emite ao fim de cada passagem.
     * Os nomes seguem o contrato do pipeline (snake_case). Campos extras, como {@code basculante}, são ignorados.
     */
    @Schema(example = """
            {"placa":"ABC1D23","confianca":0.91,"horario":"2026-10-27T08:14:03-03:00",
             "caminho_frame":"frames/p0042_q213.jpg","caminho_recorte":"recortes/p0042_q213.jpg",
             "status":"auto","camera":"portaria-1"}""")
    public record EventoPlaca(
            @NotBlank(message = "informe a placa lida") @Size(max = 10) String placa,
            @NotNull(message = "informe a confiança")
            @DecimalMin(value = "0.0", message = "a confiança vai de 0 a 1")
            @DecimalMax(value = "1.0", message = "a confiança vai de 0 a 1") BigDecimal confianca,
            @NotNull(message = "informe o horário da passagem") OffsetDateTime horario,
            @JsonProperty("caminho_frame") @Size(max = 255) String caminhoFrame,
            @JsonProperty("caminho_recorte") @Size(max = 255) String caminhoRecorte,
            @NotBlank(message = "informe o status")
            @Pattern(regexp = "auto|conferencia", message = "o status deve ser auto ou conferencia") String status,
            @Size(max = 40) String camera) {

        public String cameraOuPadrao() {
            return camera == null || camera.isBlank() ? "portaria-1" : camera.trim();
        }
    }

    public record PassagemResponse(Long id, String camera, String placaLida, String placaFinal, BigDecimal confianca,
                                   OffsetDateTime horario, StatusPipeline statusPipeline, Decisao decisao,
                                   String motivo, boolean pendente, String caminhoFrame, String caminhoRecorte,
                                   Instant recebidoEm, String resolvidoPor, Instant resolvidoEm) {

        public static PassagemResponse de(Passagem p) {
            return new PassagemResponse(p.getId(), p.getCamera(), p.getPlacaLida(), p.getPlacaFinal(),
                    p.getConfianca(), p.getHorario(), p.getStatusPipeline(), p.getDecisao(), p.getMotivo(),
                    p.isPendente(), p.getCaminhoFrame(), p.getCaminhoRecorte(), p.getRecebidoEm(),
                    p.getResolvidoPor(), p.getResolvidoEm());
        }
    }
}
