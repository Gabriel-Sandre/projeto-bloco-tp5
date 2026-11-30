package br.com.infnet.estagio.service;

import br.com.infnet.estagio.model.*;
import br.com.infnet.estagio.model.Respostas.SituacaoEstagio;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

// UC08 - Manter plano de atividades, UC09 - Registrar avaliacao periodica, UC12 - Consultar situacao do estagio
@Service
public class AcompanhamentoService {
    private final UsuarioService usuarioService;
    private final ContratoService contratoService;
    private final AvaliacaoService avaliacaoService;
    private final PlanoService planoService;
    private final CandidaturaService candidaturaService;
    private final NotificacaoService notificacaoService;

    public AcompanhamentoService(UsuarioService usuarioService, ContratoService contratoService,
                                 AvaliacaoService avaliacaoService, PlanoService planoService,
                                 CandidaturaService candidaturaService, NotificacaoService notificacaoService) {
        this.usuarioService = usuarioService;
        this.contratoService = contratoService;
        this.avaliacaoService = avaliacaoService;
        this.planoService = planoService;
        this.candidaturaService = candidaturaService;
        this.notificacaoService = notificacaoService;
    }

    // UC08, passo 2: o gestor supervisor, o RH ou o proprio estagiario consultam o plano
    public List<AtividadePlano> consultarPlano(Long usuarioId, Long contratoId) {
        Usuario usuario = usuarioService.exigirPerfil(usuarioId, PerfilAcesso.RH, PerfilAcesso.GESTOR, PerfilAcesso.ESTUDANTE);
        Contrato contrato = contratoService.obter(contratoId);
        boolean podeVer = usuario.getPerfil() == PerfilAcesso.RH
                || contrato.getGestorId().equals(usuarioId)
                || contrato.getEstudanteId().equals(usuarioId);
        if (!podeVer) {
            throw new IllegalStateException("Você não participa desse contrato");
        }
        return planoService.listarVigente(contratoId);
    }

    // UC08, passos 3 a 5: so o gestor supervisor altera; cada gravacao vira uma nova versao
    public List<AtividadePlano> salvarPlano(Long gestorId, Long contratoId, List<AtividadePlano> atividades) {
        Contrato contrato = contratoDoGestor(gestorId, contratoId);
        if (!contrato.estaAtivo()) {
            throw new IllegalStateException("O contrato " + contratoId + " não está em vigor");
        }
        List<AtividadePlano> plano = planoService.salvarNovaVersao(contratoId, atividades);
        notificacaoService.notificar(contrato.getEstudanteId(),
                "Seu plano de atividades foi atualizado (versão " + planoService.versaoAtual(contratoId) + ")");
        return plano;
    }

    // UC09, passo 1: avaliacoes ainda nao feitas dos contratos que o gestor supervisiona
    public List<Avaliacao> listarPendentesDoGestor(Long gestorId) {
        usuarioService.exigirPerfil(gestorId, PerfilAcesso.GESTOR);
        List<Avaliacao> resultado = new ArrayList<>();
        for (Contrato contrato : contratoService.listarDoGestor(gestorId)) {
            if (contrato.estaAtivo()) {
                for (Avaliacao avaliacao : avaliacaoService.listarDoContrato(contrato.getId())) {
                    if (avaliacao.estaPendente()) {
                        resultado.add(avaliacao);
                    }
                }
            }
        }
        return resultado;
    }

    // UC09, passos 2 a 5
    public Avaliacao concluirAvaliacao(Long gestorId, Long avaliacaoId, Double nota, String comentarios) {
        Avaliacao avaliacao = avaliacaoService.obter(avaliacaoId);
        Contrato contrato = contratoDoGestor(gestorId, avaliacao.getContratoId());
        avaliacaoService.concluir(avaliacao, nota, comentarios);
        notificacaoService.notificar(contrato.getEstudanteId(), "Nova avaliação disponível: nota " + nota);
        return avaliacao;
    }

    // UC12 (fluxo 2a: sem contrato, mostra as candidaturas). Somente leitura.
    public SituacaoEstagio consultarSituacao(Long estudanteId) {
        usuarioService.exigirPerfil(estudanteId, PerfilAcesso.ESTUDANTE);
        Contrato contrato = contratoService.buscarAtivoDoEstudante(estudanteId);
        if (contrato == null) {
            return new SituacaoEstagio(null, List.of(), List.of(), candidaturaService.listarDoEstudante(estudanteId));
        }
        return new SituacaoEstagio(contrato, planoService.listarVigente(contrato.getId()),
                avaliacaoService.listarDoContrato(contrato.getId()), List.of());
    }

    private Contrato contratoDoGestor(Long gestorId, Long contratoId) {
        usuarioService.exigirPerfil(gestorId, PerfilAcesso.GESTOR);
        Contrato contrato = contratoService.obter(contratoId);
        if (!contrato.getGestorId().equals(gestorId)) {
            throw new IllegalStateException("Você não é o supervisor do contrato " + contratoId);
        }
        return contrato;
    }
}
