package br.com.infnet.estagio.controller;

import br.com.infnet.estagio.model.AtividadePlano;
import br.com.infnet.estagio.model.Avaliacao;
import br.com.infnet.estagio.model.Requisicoes.AvaliacaoRequest;
import br.com.infnet.estagio.model.Requisicoes.PlanoRequest;
import br.com.infnet.estagio.model.Respostas.SituacaoEstagio;
import br.com.infnet.estagio.service.AcompanhamentoService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// UC08 - Plano de atividades, UC09 - Avaliacao periodica e UC12 - Meu estagio
@RestController
public class AcompanhamentoController {
    private final AcompanhamentoService acompanhamentoService;

    public AcompanhamentoController(AcompanhamentoService acompanhamentoService) {
        this.acompanhamentoService = acompanhamentoService;
    }

    @GetMapping("/contratos/{id}/plano")
    public List<AtividadePlano> consultarPlano(@RequestHeader("X-Usuario") Long usuarioId, @PathVariable Long id) {
        return acompanhamentoService.consultarPlano(usuarioId, id);
    }

    @PutMapping("/contratos/{id}/plano")
    public ResponseEntity<List<AtividadePlano>> salvarPlano(@RequestHeader("X-Usuario") Long usuarioId,
                                                            @PathVariable Long id,
                                                            @Valid @RequestBody PlanoRequest request) {
        return ResponseEntity.ok(acompanhamentoService.salvarPlano(usuarioId, id, request.atividades()));
    }

    @GetMapping("/avaliacoes/pendentes")
    public List<Avaliacao> pendentes(@RequestHeader("X-Usuario") Long usuarioId) {
        return acompanhamentoService.listarPendentesDoGestor(usuarioId);
    }

    @PostMapping("/avaliacoes/{id}/conclusao")
    public ResponseEntity<Avaliacao> concluir(@RequestHeader("X-Usuario") Long usuarioId, @PathVariable Long id,
                                              @Valid @RequestBody AvaliacaoRequest request) {
        return ResponseEntity.ok(acompanhamentoService.concluirAvaliacao(usuarioId, id, request.nota(),
                request.comentarios()));
    }

    @GetMapping("/meu-estagio")
    public SituacaoEstagio meuEstagio(@RequestHeader("X-Usuario") Long usuarioId) {
        return acompanhamentoService.consultarSituacao(usuarioId);
    }
}
