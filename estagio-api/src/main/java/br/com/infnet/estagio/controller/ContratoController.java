package br.com.infnet.estagio.controller;

import br.com.infnet.estagio.model.Contrato;
import br.com.infnet.estagio.model.Requisicoes.*;
import br.com.infnet.estagio.service.ContratacaoService;
import br.com.infnet.estagio.service.ContratoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// UC07 - Registrar contratacao e UC11 - Encerramento, prorrogacao ou efetivacao
@RestController
@RequestMapping("/contratos")
public class ContratoController {
    private final ContratoService contratoService;
    private final ContratacaoService contratacaoService;

    public ContratoController(ContratoService contratoService, ContratacaoService contratacaoService) {
        this.contratoService = contratoService;
        this.contratacaoService = contratacaoService;
    }

    @GetMapping
    public List<Contrato> listar(@RequestHeader("X-Usuario") Long usuarioId) {
        return contratoService.listarPara(usuarioId);
    }

    // UC07
    @PostMapping
    public ResponseEntity<Contrato> registrar(@RequestHeader("X-Usuario") Long usuarioId,
                                              @Valid @RequestBody ContratacaoRequest request) {
        Contrato contrato = contratacaoService.registrar(usuarioId, request.candidaturaId(), request.dataInicio(),
                request.dataTermino());
        return ResponseEntity.status(HttpStatus.CREATED).body(contrato);
    }

    // UC11, passo 1
    @PostMapping("/{id}/recomendacao")
    public ResponseEntity<Contrato> recomendar(@RequestHeader("X-Usuario") Long usuarioId, @PathVariable Long id,
                                               @Valid @RequestBody RecomendacaoRequest request) {
        return ResponseEntity.ok(contratoService.recomendar(usuarioId, id, request.recomendacao()));
    }

    @PostMapping("/{id}/prorrogacao")
    public ResponseEntity<Contrato> prorrogar(@RequestHeader("X-Usuario") Long usuarioId, @PathVariable Long id,
                                              @Valid @RequestBody ProrrogacaoRequest request) {
        return ResponseEntity.ok(contratoService.prorrogar(usuarioId, id, request.novaDataTermino(), request.motivo()));
    }

    @PostMapping("/{id}/efetivacao")
    public ResponseEntity<Contrato> efetivar(@RequestHeader("X-Usuario") Long usuarioId, @PathVariable Long id,
                                             @Valid @RequestBody MotivoRequest request) {
        return ResponseEntity.ok(contratoService.efetivar(usuarioId, id, request.motivo()));
    }

    @PostMapping("/{id}/encerramento")
    public ResponseEntity<Contrato> encerrar(@RequestHeader("X-Usuario") Long usuarioId, @PathVariable Long id,
                                             @Valid @RequestBody EncerramentoRequest request) {
        return ResponseEntity.ok(contratoService.encerrar(usuarioId, id, request.data(), request.motivo()));
    }
}
