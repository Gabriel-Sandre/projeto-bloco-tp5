package br.com.infnet.estagio.controller;

import br.com.infnet.estagio.model.PerfilAcesso;
import br.com.infnet.estagio.model.Requisicoes.LoginRequest;
import br.com.infnet.estagio.model.Usuario;
import br.com.infnet.estagio.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * UC14 - Autenticar e gerir perfis de acesso.
 * Depois do login, a CLI manda o id do usuario no header X-Usuario em todas as requisicoes.
 */
@RestController
public class UsuarioController {
    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @PostMapping("/login")
    public ResponseEntity<Usuario> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(usuarioService.login(request.email(), request.senha()));
    }

    @GetMapping("/usuarios")
    public List<Usuario> listar(@RequestHeader("X-Usuario") Long usuarioId) {
        usuarioService.exigirPerfil(usuarioId, PerfilAcesso.RH);
        return usuarioService.listarTodos();
    }

    // Sem o header: so pode cadastrar estudante (UC03 passo 5). Com o header de um RH: qualquer perfil.
    @PostMapping("/usuarios")
    public ResponseEntity<Usuario> cadastrar(@RequestHeader(value = "X-Usuario", required = false) Long usuarioId,
                                             @Valid @RequestBody Usuario usuario) {
        Usuario novo = usuarioService.cadastrar(usuarioId, usuario);
        return ResponseEntity.status(HttpStatus.CREATED).body(novo);
    }

    @DeleteMapping("/usuarios/{id}")
    public ResponseEntity<Void> remover(@RequestHeader("X-Usuario") Long usuarioId, @PathVariable Long id) {
        usuarioService.remover(usuarioId, id);
        return ResponseEntity.noContent().build();
    }
}
