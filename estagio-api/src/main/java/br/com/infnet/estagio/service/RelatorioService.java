package br.com.infnet.estagio.service;

import br.com.infnet.estagio.model.*;
import br.com.infnet.estagio.model.Respostas.RelatorioConsolidado;
import br.com.infnet.estagio.model.Respostas.RelatorioEstagiario;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// UC13 - Gerar relatorios de acompanhamento
@Service
public class RelatorioService {
    private final UsuarioService usuarioService;
    private final ParametrosService parametrosService;
    private final VagaService vagaService;
    private final CandidaturaService candidaturaService;
    private final ContratoService contratoService;
    private final AvaliacaoService avaliacaoService;
    private final PlanoService planoService;

    public RelatorioService(UsuarioService usuarioService, ParametrosService parametrosService,
                            VagaService vagaService, CandidaturaService candidaturaService,
                            ContratoService contratoService, AvaliacaoService avaliacaoService,
                            PlanoService planoService) {
        this.usuarioService = usuarioService;
        this.parametrosService = parametrosService;
        this.vagaService = vagaService;
        this.candidaturaService = candidaturaService;
        this.contratoService = contratoService;
        this.avaliacaoService = avaliacaoService;
        this.planoService = planoService;
    }

    // UC13, visao consolidada do programa
    public RelatorioConsolidado consolidado(Long rhId) {
        usuarioService.exigirPerfil(rhId, PerfilAcesso.RH);
        LocalDate hoje = LocalDate.now();
        int antecedencia = parametrosService.obter().getAntecedenciaAvisoDias();

        int vagasAbertas = 0;
        for (Vaga vaga : vagaService.listarTodas()) {
            if (vagaService.inscricoesAbertas(vaga)) {
                vagasAbertas++;
            }
        }
        int candidaturasEmAndamento = 0;
        for (Candidatura candidatura : candidaturaService.listarTodas()) {
            if (candidaturaService.estaEmAndamento(candidatura)) {
                candidaturasEmAndamento++;
            }
        }
        int avaliacoesVencidas = 0;
        int contratosAVencer = 0;
        List<Contrato> ativos = contratoService.listarAtivos();
        for (Contrato contrato : ativos) {
            avaliacoesVencidas += avaliacaoService.listarVencidas(contrato.getId()).size();
            if (!contrato.getDataTermino().isAfter(hoje.plusDays(antecedencia))) {
                contratosAVencer++;
            }
        }
        return new RelatorioConsolidado(vagasAbertas, candidaturasEmAndamento, ativos.size(),
                avaliacoesVencidas, contratosAVencer);
    }

    // UC13, relatorio para a instituicao de ensino (fluxo 3a: sem dados -> erro)
    public List<RelatorioEstagiario> daInstituicao(Long rhId, String instituicao) {
        usuarioService.exigirPerfil(rhId, PerfilAcesso.RH);
        List<RelatorioEstagiario> linhas = new ArrayList<>();
        for (Contrato contrato : contratoService.listarTodos()) {
            Usuario estudante = usuarioService.buscarPeloId(contrato.getEstudanteId());
            if (estudante == null || !estudante.getInstituicao().equalsIgnoreCase(instituicao)) {
                continue;
            }
            int concluidas = 0;
            int pendentes = 0;
            double somaNotas = 0;
            for (Avaliacao avaliacao : avaliacaoService.listarDoContrato(contrato.getId())) {
                if (avaliacao.estaPendente()) {
                    pendentes++;
                } else {
                    concluidas++;
                    somaNotas += avaliacao.getNota();
                }
            }
            Double media = concluidas == 0 ? null : somaNotas / concluidas;
            linhas.add(new RelatorioEstagiario(estudante.getNome(), contrato.getId(), contrato.getStatus(),
                    contrato.getDataInicio(), contrato.getDataTermino(),
                    planoService.listarVigente(contrato.getId()).size(), concluidas, pendentes, media));
        }
        if (linhas.isEmpty()) {
            throw new IllegalArgumentException("Não há estagiários da instituição " + instituicao);
        }
        return linhas;
    }
}
