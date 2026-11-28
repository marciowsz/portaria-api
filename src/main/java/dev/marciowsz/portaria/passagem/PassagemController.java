package dev.marciowsz.portaria.passagem;

import java.util.List;

import dev.marciowsz.portaria.auditoria.RegistroResponse;
import dev.marciowsz.portaria.passagem.PassagemDtos.PassagemResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/passagens")
@Tag(name = "Passagens", description = "Consulta das passagens e do histórico de cada decisão")
@SecurityRequirement(name = "operador")
class PassagemController {

    private final PassagemService servico;

    PassagemController(PassagemService servico) {
        this.servico = servico;
    }

    @GetMapping
    @Operation(summary = "Pesquisa passagens por placa, decisão ou pendência (mais recentes primeiro)")
    Page<PassagemResponse> pesquisar(@RequestParam(required = false) String placa,
                                     @RequestParam(required = false) Decisao decisao,
                                     @RequestParam(required = false) Boolean pendente,
                                     @PageableDefault(size = 20, sort = "horario", direction = Sort.Direction.DESC)
                                     Pageable pageable) {
        return servico.pesquisar(placa, decisao, pendente, pageable).map(PassagemResponse::de);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detalhe de uma passagem")
    PassagemResponse buscar(@PathVariable Long id) {
        return PassagemResponse.de(servico.buscar(id));
    }

    @GetMapping("/{id}/historico")
    @Operation(summary = "Tudo o que aconteceu com a passagem, em ordem: decisão automática, correções, resolução")
    List<RegistroResponse> historico(@PathVariable Long id) {
        return servico.historico(id).stream().map(RegistroResponse::de).toList();
    }
}
