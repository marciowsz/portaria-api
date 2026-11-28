package dev.marciowsz.portaria.veiculo;

import java.net.URI;

import dev.marciowsz.portaria.veiculo.VeiculoDtos.AlteracaoVeiculo;
import dev.marciowsz.portaria.veiculo.VeiculoDtos.Bloqueio;
import dev.marciowsz.portaria.veiculo.VeiculoDtos.NovoVeiculo;
import dev.marciowsz.portaria.veiculo.VeiculoDtos.VeiculoResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/veiculos")
@Tag(name = "Veículos", description = "Cadastro de veículos autorizados e bloqueios")
@SecurityRequirement(name = "operador")
class VeiculoController {

    private final VeiculoService servico;

    VeiculoController(VeiculoService servico) {
        this.servico = servico;
    }

    @GetMapping
    @Operation(summary = "Lista veículos, opcionalmente filtrando pela situação")
    Page<VeiculoResponse> listar(@RequestParam(required = false) Situacao situacao,
                                 @PageableDefault(size = 20, sort = "placa") Pageable pageable) {
        return servico.listar(situacao, pageable).map(VeiculoResponse::de);
    }

    @GetMapping("/{placa}")
    @Operation(summary = "Busca um veículo pela placa")
    VeiculoResponse buscar(@PathVariable String placa) {
        return VeiculoResponse.de(servico.buscar(placa));
    }

    @PostMapping
    @Operation(summary = "Cadastra um veículo autorizado (somente ADMIN)")
    ResponseEntity<VeiculoResponse> cadastrar(@Valid @RequestBody NovoVeiculo corpo, Authentication auth) {
        Veiculo v = servico.cadastrar(corpo.placa(), corpo.descricao(), auth.getName());
        return ResponseEntity.created(URI.create("/veiculos/" + v.getPlaca())).body(VeiculoResponse.de(v));
    }

    @PutMapping("/{placa}")
    @Operation(summary = "Altera a descrição de um veículo (somente ADMIN)")
    VeiculoResponse alterar(@PathVariable String placa, @Valid @RequestBody AlteracaoVeiculo corpo, Authentication auth) {
        return VeiculoResponse.de(servico.alterar(placa, corpo.descricao(), auth.getName()));
    }

    @PostMapping("/{placa}/bloqueio")
    @Operation(summary = "Bloqueia o veículo: as próximas passagens dele serão negadas (somente ADMIN)")
    VeiculoResponse bloquear(@PathVariable String placa, @Valid @RequestBody Bloqueio corpo, Authentication auth) {
        return VeiculoResponse.de(servico.bloquear(placa, corpo.motivo(), auth.getName()));
    }

    @PostMapping("/{placa}/desbloqueio")
    @Operation(summary = "Remove o bloqueio do veículo (somente ADMIN)")
    VeiculoResponse desbloquear(@PathVariable String placa, Authentication auth) {
        return VeiculoResponse.de(servico.desbloquear(placa, auth.getName()));
    }
}
