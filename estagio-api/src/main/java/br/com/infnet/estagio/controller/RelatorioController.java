package br.com.infnet.estagio.controller;

import br.com.infnet.estagio.model.Respostas.RelatorioConsolidado;
import br.com.infnet.estagio.model.Respostas.RelatorioEstagiario;
import br.com.infnet.estagio.service.RelatorioService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// UC13 - Gerar relatorios de acompanhamento
@RestController
@RequestMapping("/relatorios")
public class RelatorioController {
    private final RelatorioService relatorioService;

    public RelatorioController(RelatorioService relatorioService) {
        this.relatorioService = relatorioService;
    }

    @GetMapping("/consolidado")
    public RelatorioConsolidado consolidado(@RequestHeader("X-Usuario") Long usuarioId) {
        return relatorioService.consolidado(usuarioId);
    }

    @GetMapping("/instituicao")
    public List<RelatorioEstagiario> daInstituicao(@RequestHeader("X-Usuario") Long usuarioId,
                                                   @RequestParam String nome) {
        return relatorioService.daInstituicao(usuarioId, nome);
    }
}
