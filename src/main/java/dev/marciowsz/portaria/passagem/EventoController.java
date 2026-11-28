package dev.marciowsz.portaria.passagem;

import java.net.URI;

import dev.marciowsz.portaria.passagem.PassagemDtos.EventoPlaca;
import dev.marciowsz.portaria.passagem.PassagemDtos.PassagemResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Eventos", description = "Entrada do leitor de placas")
@SecurityRequirement(name = "camera")
class EventoController {

    private final PassagemService servico;

    EventoController(PassagemService servico) {
        this.servico = servico;
    }

    @PostMapping("/eventos")
    @Operation(summary = "Recebe o evento de uma passagem e devolve a decisão",
            description = "Idempotente: reenviar o mesmo evento (mesma câmera, placa e horário) devolve a passagem "
                    + "já gravada com status 200, sem criar outra.")
    @ApiResponse(responseCode = "201", description = "Passagem nova registrada")
    @ApiResponse(responseCode = "200", description = "Evento repetido: devolve a passagem já existente")
    ResponseEntity<PassagemResponse> receber(@Valid @RequestBody EventoPlaca evento) {
        PassagemService.Recebimento r;
        try {
            r = servico.receber(evento);
        } catch (DataIntegrityViolationException corrida) {
            // Dois envios iguais chegaram ao mesmo tempo e o outro gravou primeiro.
            Passagem existente = servico.buscarEvento(evento).orElseThrow(() -> corrida);
            r = new PassagemService.Recebimento(existente, false);
        }
        PassagemResponse corpo = PassagemResponse.de(r.passagem());
        return r.nova()
                ? ResponseEntity.created(URI.create("/passagens/" + corpo.id())).body(corpo)
                : ResponseEntity.ok(corpo);
    }
}
