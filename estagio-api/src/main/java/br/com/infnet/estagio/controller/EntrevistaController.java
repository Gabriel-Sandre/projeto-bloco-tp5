package br.com.infnet.estagio.controller;

import br.com.infnet.estagio.model.Entrevista;
import br.com.infnet.estagio.service.EntrevistaService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// UC05 - Agendar entrevista
@RestController
@RequestMapping("/entrevistas")
public class EntrevistaController {
    private final EntrevistaService entrevistaService;

    public EntrevistaController(EntrevistaService entrevistaService) {
        this.entrevistaService = entrevistaService;
    }

    @GetMapping
    public List<Entrevista> listar(@RequestParam Long candidaturaId) {
        return entrevistaService.listarDaCandidatura(candidaturaId);
    }

    @PostMapping
    public ResponseEntity<Entrevista> agendar(@RequestHeader("X-Usuario") Long usuarioId,
                                              @Valid @RequestBody Entrevista entrevista) {
        return ResponseEntity.status(HttpStatus.CREATED).body(entrevistaService.agendar(usuarioId, entrevista));
    }
}
