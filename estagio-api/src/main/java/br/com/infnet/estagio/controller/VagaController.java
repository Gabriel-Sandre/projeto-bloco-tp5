package br.com.infnet.estagio.controller;

import br.com.infnet.estagio.model.ErrorResponse;
import br.com.infnet.estagio.model.Requisicoes.DivulgarRequest;
import br.com.infnet.estagio.model.Requisicoes.MotivoRequest;
import br.com.infnet.estagio.model.StatusVaga;
import br.com.infnet.estagio.model.Vaga;
import br.com.infnet.estagio.service.VagaService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// UC01, UC02 e a consulta de vagas do UC03
@RestController
@RequestMapping("/vagas")
public class VagaController {
    private final VagaService vagaService;

    public VagaController(VagaService vagaService) {
        this.vagaService = vagaService;
    }

    @GetMapping
    public List<Vaga> listar(@RequestParam(required = false) StatusVaga status) {
        if (status == null) {
            return vagaService.listarTodas();
        }
        return vagaService.filtrarPorStatus(status);
    }

    // UC03, passo 2: vagas com inscricoes abertas (filtros opcionais)
    @GetMapping("/abertas")
    public List<Vaga> listarAbertas(@RequestParam(required = false) String area,
                                    @RequestParam(required = false) String curso) {
        return vagaService.listarAbertas(area, curso);
    }

    @GetMapping("/{id}")
    public ResponseEntity buscarPeloId(@PathVariable Long id) {
        if (id <= 0) {
            return ResponseEntity.badRequest().body(new ErrorResponse("Id inválido"));
        }
        Vaga vaga = vagaService.buscarPeloId(id);
        if (vaga != null) {
            return ResponseEntity.ok().body(vaga);
        }
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ErrorResponse("Vaga não localizada"));
    }

    // UC01: o gestor solicita a vaga
    @PostMapping
    public ResponseEntity<Vaga> solicitar(@RequestHeader("X-Usuario") Long usuarioId, @Valid @RequestBody Vaga vaga) {
        return ResponseEntity.status(HttpStatus.CREATED).body(vagaService.solicitar(usuarioId, vaga));
    }

    // UC01, fluxo 5a: o gestor corrige a vaga devolvida e reenvia
    @PutMapping("/{id}")
    public ResponseEntity<Vaga> reenviar(@RequestHeader("X-Usuario") Long usuarioId, @PathVariable Long id,
                                         @Valid @RequestBody Vaga vaga) {
        return ResponseEntity.ok(vagaService.reenviar(usuarioId, id, vaga));
    }

    // UC02: o RH divulga, devolve ou cancela
    @PostMapping("/{id}/divulgar")
    public ResponseEntity<Vaga> divulgar(@RequestHeader("X-Usuario") Long usuarioId, @PathVariable Long id,
                                         @Valid @RequestBody DivulgarRequest request) {
        return ResponseEntity.ok(vagaService.divulgar(usuarioId, id, request.fimInscricoes()));
    }

    @PostMapping("/{id}/devolver")
    public ResponseEntity<Vaga> devolver(@RequestHeader("X-Usuario") Long usuarioId, @PathVariable Long id,
                                         @Valid @RequestBody MotivoRequest request) {
        return ResponseEntity.ok(vagaService.devolver(usuarioId, id, request.motivo()));
    }

    @PostMapping("/{id}/cancelar")
    public ResponseEntity<Vaga> cancelar(@RequestHeader("X-Usuario") Long usuarioId, @PathVariable Long id,
                                         @Valid @RequestBody MotivoRequest request) {
        return ResponseEntity.ok(vagaService.cancelar(usuarioId, id, request.motivo()));
    }
}
