package br.com.infnet.estagio.service;

import br.com.infnet.estagio.model.*;
import org.springframework.stereotype.Service;

import java.time.LocalDate;

/**
 * UC10 - Notificar prazos a vencer. No TP2 o ator era o Temporizador (uma rotina diaria);
 * aqui o RH dispara a verificacao pela CLI (POST /notificacoes/verificar-prazos).
 */
@Service
public class PrazoService {
    private static final int PRAZO_PLANO_DIAS = 15;

    private final UsuarioService usuarioService;
    private final ParametrosService parametrosService;
    private final ContratoService contratoService;
    private final AvaliacaoService avaliacaoService;
    private final PlanoService planoService;
    private final CandidaturaService candidaturaService;
    private final NotificacaoService notificacaoService;

    public PrazoService(UsuarioService usuarioService, ParametrosService parametrosService,
                        ContratoService contratoService, AvaliacaoService avaliacaoService,
                        PlanoService planoService, CandidaturaService candidaturaService,
                        NotificacaoService notificacaoService) {
        this.usuarioService = usuarioService;
        this.parametrosService = parametrosService;
        this.contratoService = contratoService;
        this.avaliacaoService = avaliacaoService;
        this.planoService = planoService;
        this.candidaturaService = candidaturaService;
        this.notificacaoService = notificacaoService;
    }

    // UC10, passos 1 a 5 (fluxo 2a: nada a avisar devolve 0). Devolve quantos avisos foram gerados.
    public int verificarPrazos(Long rhId) {
        usuarioService.exigirPerfil(rhId, PerfilAcesso.RH);
        LocalDate hoje = LocalDate.now();
        int antecedencia = parametrosService.obter().getAntecedenciaAvisoDias();
        int avisos = 0;

        for (Contrato contrato : contratoService.listarAtivos()) {
            // contrato que termina dentro da antecedencia configurada
            if (!contrato.getDataTermino().isAfter(hoje.plusDays(antecedencia))) {
                avisos += avisar(contrato.getGestorId(), "Contrato " + contrato.getId() + " termina em " + contrato.getDataTermino());
                avisos += avisarRh("Contrato " + contrato.getId() + " termina em " + contrato.getDataTermino());
            }
            // plano de atividades nao cadastrado depois do prazo
            if (hoje.isAfter(contrato.getDataInicio().plusDays(PRAZO_PLANO_DIAS))
                    && planoService.listarVigente(contrato.getId()).isEmpty()) {
                avisos += avisar(contrato.getGestorId(), "Contrato " + contrato.getId() + " ainda não tem plano de atividades");
            }
            // avaliacoes atrasadas ou perto de vencer
            for (Avaliacao avaliacao : avaliacaoService.listarDoContrato(contrato.getId())) {
                if (avaliacao.estaPendente() && hoje.isAfter(avaliacao.getDataPrevista())) {
                    String mensagem = "Avaliação " + avaliacao.getId() + " do contrato " + contrato.getId()
                            + " está atrasada (prevista " + avaliacao.getDataPrevista() + ")";
                    avisos += avisar(contrato.getGestorId(), mensagem);
                    avisos += avisarRh(mensagem);
                } else if (avaliacao.estaPendente() && !avaliacao.getDataPrevista().isAfter(hoje.plusDays(antecedencia))) {
                    avisos += avisar(contrato.getGestorId(), "Avaliação " + avaliacao.getId() + " vence em "
                            + avaliacao.getDataPrevista());
                }
            }
        }
        // confirmacoes de vinculo ainda sem resposta
        for (Candidatura candidatura : candidaturaService.listarTodas()) {
            if (candidatura.getStatusVinculo() == StatusVinculo.PENDENTE) {
                avisos += avisarRh("Candidatura " + candidatura.getId() + " aguarda a confirmação de vínculo da instituição");
            }
        }
        return avisos;
    }

    // UC10, passo 5: o mesmo aviso nao e repetido no mesmo dia
    private int avisar(Long usuarioId, String mensagem) {
        if (notificacaoService.jaNotificadoHoje(usuarioId, mensagem)) {
            return 0;
        }
        notificacaoService.notificar(usuarioId, mensagem);
        return 1;
    }

    private int avisarRh(String mensagem) {
        int total = 0;
        for (Usuario rh : usuarioService.listarPorPerfil(PerfilAcesso.RH)) {
            total += avisar(rh.getId(), mensagem);
        }
        return total;
    }
}
