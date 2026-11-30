package br.com.infnet.estagio.controller;

import br.com.infnet.estagio.model.Candidatura;
import br.com.infnet.estagio.model.Requisicoes.CandidaturaRequest;
import br.com.infnet.estagio.model.Requisicoes.ResultadoEtapaRequest;
import br.com.infnet.estagio.model.Requisicoes.RespostaVinculoRequest;
import br.com.infnet.estagio.service.CandidaturaService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// UC03, UC04, UC06 e UC19
@RestController
@RequestMapping("/candidaturas")
public class CandidaturaController {
    private final CandidaturaService candidaturaService;

    public CandidaturaController(CandidaturaService candidaturaService) {
        this.candidaturaService = candidaturaService;
    }

    // UC04, passo 2: candidatos de uma vaga (RH ou gestor)
    @GetMapping
    public List<Candidatura> listarDaVaga(@RequestHeader("X-Usuario") Long usuarioId, @RequestParam Long vagaId) {
        return candidaturaService.listarDaVaga(usuarioId, vagaId);
    }

    // UC19, passo 1: "Minhas candidaturas"
    @GetMapping("/minhas")
    public List<Candidatura> minhas(@RequestHeader("X-Usuario") Long usuarioId) {
        return candidaturaService.listarDoEstudante(usuarioId);
    }

    // UC03: o estudante se candidata
    @PostMapping
    public ResponseEntity<Candidatura> candidatar(@RequestHeader("X-Usuario") Long usuarioId,
                                                  @Valid @RequestBody CandidaturaRequest request) {
        Candidatura nova = candidaturaService.candidatar(usuarioId, request.vagaId());
        return ResponseEntity.status(HttpStatus.CREATED).body(nova);
    }

    // UC04, passos 3 e 4
    @PostMapping("/{id}/resultado")
    public ResponseEntity<Candidatura> registrarResultado(@RequestHeader("X-Usuario") Long usuarioId,
                                                          @PathVariable Long id,
                                                          @Valid @RequestBody ResultadoEtapaRequest request) {
        return ResponseEntity.ok(candidaturaService.registrarResultado(usuarioId, id, request.aprovado(),
                request.observacao()));
    }

    // UC04, passo 5
    @PostMapping("/{id}/selecionar")
    public ResponseEntity<Candidatura> selecionar(@RequestHeader("X-Usuario") Long usuarioId, @PathVariable Long id) {
        return ResponseEntity.ok(candidaturaService.selecionar(usuarioId, id));
    }

    // UC19
    @PostMapping("/{id}/desistir")
    public ResponseEntity<Candidatura> desistir(@RequestHeader("X-Usuario") Long usuarioId, @PathVariable Long id) {
        return ResponseEntity.ok(candidaturaService.desistir(usuarioId, id));
    }

    // UC06, passos 1 e 2: o RH pede a confirmacao do vinculo
    @PostMapping("/{id}/vinculo")
    public ResponseEntity<Candidatura> solicitarVinculo(@RequestHeader("X-Usuario") Long usuarioId,
                                                        @PathVariable Long id) {
        return ResponseEntity.ok(candidaturaService.solicitarVinculo(usuarioId, id));
    }

    // UC06: pedidos que o coordenador precisa responder
    @GetMapping("/vinculos-pendentes")
    public List<Candidatura> vinculosPendentes(@RequestHeader("X-Usuario") Long usuarioId) {
        return candidaturaService.listarVinculosPendentes(usuarioId);
    }

    // UC06, passos 3 a 5: o coordenador confirma ou recusa
    @PostMapping("/{id}/vinculo/resposta")
    public ResponseEntity<Candidatura> responderVinculo(@RequestHeader("X-Usuario") Long usuarioId,
                                                        @PathVariable Long id,
                                                        @Valid @RequestBody RespostaVinculoRequest request) {
        return ResponseEntity.ok(candidaturaService.responderVinculo(usuarioId, id, request.confirmado(),
                request.motivo()));
    }
}
