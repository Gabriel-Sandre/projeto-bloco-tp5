package br.com.infnet.estagio.service;

import br.com.infnet.estagio.model.Notificacao;
import br.com.infnet.estagio.model.PerfilAcesso;
import br.com.infnet.estagio.model.Usuario;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Avisos do sistema. No TP4 eles iam por e-mail; aqui ficam no "painel" de cada usuario
 * (GET /notificacoes), que e o que o passo 4 do UC10 tambem pede.
 */
@Service
public class NotificacaoService {
    private static final String ARQUIVO = "notificacoes.csv";
    private static final String CABECALHO = "id;usuarioId;mensagem;data";

    private final CsvService csv;
    private final UsuarioService usuarioService;
    private final List<Notificacao> notificacoes = new ArrayList<>();
    private Long proximoId = 1L;

    public NotificacaoService(CsvService csv, UsuarioService usuarioService) {
        this.csv = csv;
        this.usuarioService = usuarioService;
        for (String[] c : csv.ler(ARQUIVO)) {
            Notificacao n = new Notificacao(Long.parseLong(c[0]), Long.parseLong(c[1]), c[2], LocalDate.parse(c[3]));
            notificacoes.add(n);
            proximoId = Math.max(proximoId, n.getId() + 1);
        }
    }

    public void notificar(Long usuarioId, String mensagem) {
        notificacoes.add(new Notificacao(proximoId++, usuarioId, mensagem, LocalDate.now()));
        salvar();
    }

    public void notificarPerfil(PerfilAcesso perfil, String mensagem) {
        for (Usuario usuario : usuarioService.listarPorPerfil(perfil)) {
            notificar(usuario.getId(), mensagem);
        }
    }

    // UC10, passo 5: nao repete o mesmo aviso para a mesma pessoa no mesmo dia
    public boolean jaNotificadoHoje(Long usuarioId, String mensagem) {
        for (Notificacao n : notificacoes) {
            if (n.getUsuarioId().equals(usuarioId) && n.getMensagem().equals(mensagem)
                    && n.getData().equals(LocalDate.now())) {
                return true;
            }
        }
        return false;
    }

    public List<Notificacao> listarDoUsuario(Long usuarioId) {
        List<Notificacao> resultado = new ArrayList<>();
        for (Notificacao n : notificacoes) {
            if (n.getUsuarioId().equals(usuarioId)) {
                resultado.add(n);
            }
        }
        return resultado;
    }

    private void salvar() {
        List<String> linhas = new ArrayList<>();
        for (Notificacao n : notificacoes) {
            linhas.add(CsvService.linha(n.getId(), n.getUsuarioId(), n.getMensagem(), n.getData()));
        }
        csv.gravar(ARQUIVO, CABECALHO, linhas);
    }
}
