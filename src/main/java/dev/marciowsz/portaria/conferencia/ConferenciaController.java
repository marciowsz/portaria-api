package dev.marciowsz.portaria.conferencia;

import dev.marciowsz.portaria.passagem.PassagemDtos.PassagemResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/conferencias")
@Tag(name = "Conferência", description = "Fila de leituras que precisam de um operador")
@SecurityRequirement(name = "operador")
class ConferenciaController {

    record Aprovacao(@Size(max = 200) String observacao) {}

    record Correcao(@NotBlank(message = "informe a placa correta") String placa) {}

    record Negativa(@NotBlank(message = "informe o motivo") @Size(max = 200) String motivo) {}

    private final ConferenciaService servico;

    ConferenciaController(ConferenciaService servico) {
        this.servico = servico;
    }

    @GetMapping
    @Operation(summary = "Passagens pendentes, da mais antiga para a mais nova")
    Page<PassagemResponse> pendentes(
            @PageableDefault(size = 20, sort = "recebidoEm", direction = Sort.Direction.ASC) Pageable pageable) {
        return servico.pendentes(pageable).map(PassagemResponse::de);
    }

    @PostMapping("/{id}/aprovacao")
    @Operation(summary = "Libera a passagem (não vale para veículo bloqueado)")
    PassagemResponse aprovar(@PathVariable Long id, @Valid @RequestBody(required = false) Aprovacao corpo,
                             Authentication auth) {
        return PassagemResponse.de(servico.aprovar(id, corpo == null ? null : corpo.observacao(), auth.getName()));
    }

    @PostMapping("/{id}/correcao")
    @Operation(summary = "Corrige a placa lida; libera ou nega pelo cadastro, ou continua pendente se não houver cadastro")
    PassagemResponse corrigir(@PathVariable Long id, @Valid @RequestBody Correcao corpo, Authentication auth) {
        return PassagemResponse.de(servico.corrigir(id, corpo.placa(), auth.getName()));
    }

    @PostMapping("/{id}/negativa")
    @Operation(summary = "Nega a passagem informando o motivo")
    PassagemResponse negar(@PathVariable Long id, @Valid @RequestBody Negativa corpo, Authentication auth) {
        return PassagemResponse.de(servico.negar(id, corpo.motivo(), auth.getName()));
    }
}
