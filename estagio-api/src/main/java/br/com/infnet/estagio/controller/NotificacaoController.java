package br.com.infnet.estagio.controller;

import br.com.infnet.estagio.model.Notificacao;
import br.com.infnet.estagio.model.Respostas.Mensagem;
import br.com.infnet.estagio.service.NotificacaoService;
import br.com.infnet.estagio.service.PrazoService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// UC10 - Notificar prazos a vencer (e o painel de avisos de cada usuario)
@RestController
@RequestMapping("/notificacoes")
public class NotificacaoController {
    private final NotificacaoService notificacaoService;
    private final PrazoService prazoService;

    public NotificacaoController(NotificacaoService notificacaoService, PrazoService prazoService) {
        this.notificacaoService = notificacaoService;
        this.prazoService = prazoService;
    }

    @GetMapping
    public List<Notificacao> minhas(@RequestHeader("X-Usuario") Long usuarioId) {
        return notificacaoService.listarDoUsuario(usuarioId);
    }

    @PostMapping("/verificar-prazos")
    public ResponseEntity<Mensagem> verificarPrazos(@RequestHeader("X-Usuario") Long usuarioId) {
        int avisos = prazoService.verificarPrazos(usuarioId);
        return ResponseEntity.ok(new Mensagem(avisos == 0 ? "Nenhum prazo a avisar hoje"
                : avisos + " aviso(s) gerado(s)"));
    }
}
