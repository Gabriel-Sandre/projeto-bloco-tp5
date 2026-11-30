package br.com.infnet.estagio.service;

import br.com.infnet.estagio.model.*;
import org.springframework.stereotype.Service;

import java.time.LocalDate;

/**
 * UC07 - Registrar contratacao. Fica separado do ContratoService porque usa
 * a candidatura, o contrato, a vaga e o calendario de avaliacoes ao mesmo tempo.
 */
@Service
public class ContratacaoService {
    private final UsuarioService usuarioService;
    private final CandidaturaService candidaturaService;
    private final ContratoService contratoService;
    private final VagaService vagaService;
    private final AvaliacaoService avaliacaoService;
    private final ParametrosService parametrosService;
    private final NotificacaoService notificacaoService;

    public ContratacaoService(UsuarioService usuarioService, CandidaturaService candidaturaService,
                              ContratoService contratoService, VagaService vagaService,
                              AvaliacaoService avaliacaoService, ParametrosService parametrosService,
                              NotificacaoService notificacaoService) {
        this.usuarioService = usuarioService;
        this.candidaturaService = candidaturaService;
        this.contratoService = contratoService;
        this.vagaService = vagaService;
        this.avaliacaoService = avaliacaoService;
        this.parametrosService = parametrosService;
        this.notificacaoService = notificacaoService;
    }

    // UC07, passos 1 a 5 (fluxos 4a - RN03, 4b - RN02 e 4c - RN01)
    public Contrato registrar(Long rhId, Long candidaturaId, LocalDate dataInicio, LocalDate dataTermino) {
        usuarioService.exigirPerfil(rhId, PerfilAcesso.RH);
        Candidatura candidatura = candidaturaService.obter(candidaturaId);
        if (candidatura.getStatus() != StatusCandidatura.SELECIONADO) {
            throw new IllegalStateException("A candidatura " + candidaturaId + " não está selecionada");
        }
        if (candidatura.getStatusVinculo() != StatusVinculo.CONFIRMADO) {
            throw new IllegalStateException("RN03: o vínculo com a instituição de ensino não foi confirmado (UC06)");
        }
        if (!dataTermino.isAfter(dataInicio)) {
            throw new IllegalArgumentException("O término deve ser depois do início");
        }
        Parametros parametros = parametrosService.obter();
        LocalDate dataMaxima = dataInicio.plusMonths(parametros.getDuracaoMaximaMeses());
        if (dataTermino.isAfter(dataMaxima)) {
            throw new IllegalStateException("RN02: a duração passa do limite do programa. Data máxima: " + dataMaxima);
        }
        Contrato emVigor = contratoService.buscarAtivoDoEstudante(candidatura.getEstudanteId());
        if (emVigor != null) {
            throw new IllegalStateException("RN01: o estudante já tem o contrato " + emVigor.getId() + " em vigor");
        }

        Vaga vaga = vagaService.obter(candidatura.getVagaId());
        Contrato contrato = contratoService.adicionar(new Contrato(null, candidaturaId, candidatura.getEstudanteId(),
                vaga.getId(), vaga.getGestorId(), dataInicio, dataTermino, StatusContrato.ATIVO, null, null));
        avaliacaoService.gerarCalendario(contrato, parametros.getPeriodicidadeAvaliacaoDias());

        // pos-condicao: quando todas as vagas da solicitacao foram preenchidas
        if (contratoService.listarDaVaga(vaga.getId()).size() >= vaga.getQuantidade()) {
            vagaService.marcarPreenchida(vaga.getId());
        }
        String mensagem = "Contrato " + contrato.getId() + " registrado: de " + dataInicio + " a " + dataTermino;
        notificacaoService.notificar(contrato.getGestorId(), mensagem);
        notificacaoService.notificar(contrato.getEstudanteId(), mensagem);
        return contrato;
    }
}
