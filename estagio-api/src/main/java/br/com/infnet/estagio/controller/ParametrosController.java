package br.com.infnet.estagio.controller;

import br.com.infnet.estagio.model.Parametros;
import br.com.infnet.estagio.service.ParametrosService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

// UC20 - Configurar parametros do programa
@RestController
@RequestMapping("/parametros")
public class ParametrosController {
    private final ParametrosService parametrosService;

    public ParametrosController(ParametrosService parametrosService) {
        this.parametrosService = parametrosService;
    }

    @GetMapping
    public Parametros obter() {
        return parametrosService.obter();
    }

    @PutMapping
    public ResponseEntity<Parametros> atualizar(@RequestHeader("X-Usuario") Long usuarioId,
                                                @Valid @RequestBody Parametros parametros) {
        return ResponseEntity.ok(parametrosService.atualizar(usuarioId, parametros));
    }
}
