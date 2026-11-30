package br.com.infnet.estagio.service;

import br.com.infnet.estagio.exception.NaoEncontradoException;
import br.com.infnet.estagio.model.*;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// Contratos: consultas (RN01) e UC11 - Registrar encerramento, prorrogacao ou efetivacao
@Service
public class ContratoService {
    private static final String ARQUIVO = "contratos.csv";
    private static final String CABECALHO =
            "id;candidaturaId;estudanteId;vagaId;gestorId;dataInicio;dataTermino;status;motivo;recomendacao";

    private final CsvService csv;
    private final UsuarioService usuarioService;
    private final ParametrosService parametrosService;
    private final AvaliacaoService avaliacaoService;
    private final NotificacaoService notificacaoService;
    private final List<Contrato> contratos = new ArrayList<>();
    private Long proximoId = 1L;

    public ContratoService(CsvService csv, UsuarioService usuarioService, ParametrosService parametrosService,
                           AvaliacaoService avaliacaoService, NotificacaoService notificacaoService) {
        this.csv = csv;
        this.usuarioService = usuarioService;
        this.parametrosService = parametrosService;
        this.avaliacaoService = avaliacaoService;
        this.notificacaoService = notificacaoService;
        carregar();
        if (contratos.isEmpty()) {
            // Contrato de exemplo: Ana (6), vaga 1, supervisionada pelo Carlos (2)
            adicionar(new Contrato(null, 1L, 6L, 1L, 2L, LocalDate.now().minusDays(100),
                    LocalDate.now().plusDays(80), StatusContrato.ATIVO, null, null));
        }
    }

    public List<Contrato> listarTodos() {
        return contratos;
    }

    public Contrato obter(Long id) {
        for (Contrato contrato : contratos) {
            if (contrato.getId().equals(id)) {
                return contrato;
            }
        }
        throw new NaoEncontradoException("Contrato " + id + " não encontrado");
    }

    public List<Contrato> listarAtivos() {
        List<Contrato> resultado = new ArrayList<>();
        for (Contrato contrato : contratos) {
            if (contrato.estaAtivo()) {
                resultado.add(contrato);
            }
        }
        return resultado;
    }

    public List<Contrato> listarDoGestor(Long gestorId) {
        List<Contrato> resultado = new ArrayList<>();
        for (Contrato contrato : contratos) {
            if (contrato.getGestorId().equals(gestorId)) {
                resultado.add(contrato);
            }
        }
        return resultado;
    }

    // RH ve todos os contratos; o gestor ve so os que supervisiona
    public List<Contrato> listarPara(Long usuarioId) {
        Usuario usuario = usuarioService.exigirPerfil(usuarioId, PerfilAcesso.RH, PerfilAcesso.GESTOR);
        if (usuario.getPerfil() == PerfilAcesso.RH) {
            return contratos;
        }
        return listarDoGestor(usuarioId);
    }

    public List<Contrato> listarDaVaga(Long vagaId) {
        List<Contrato> resultado = new ArrayList<>();
        for (Contrato contrato : contratos) {
            if (contrato.getVagaId().equals(vagaId)) {
                resultado.add(contrato);
            }
        }
        return resultado;
    }

    // RN01: o contrato em vigor do estudante (ou null)
    public Contrato buscarAtivoDoEstudante(Long estudanteId) {
        for (Contrato contrato : contratos) {
            if (contrato.getEstudanteId().equals(estudanteId) && contrato.estaAtivo()) {
                return contrato;
            }
        }
        return null;
    }

    public boolean possuiContratoAtivo(Long estudanteId) {
        return buscarAtivoDoEstudante(estudanteId) != null;
    }

    // UC07 passo 5: grava o contrato novo (as regras ficam no ContratacaoService)
    public Contrato adicionar(Contrato contrato) {
        contrato.setId(proximoId++);
        contratos.add(contrato);
        salvar();
        return contrato;
    }

    // UC11, passo 1: o gestor supervisor registra a recomendacao
    public Contrato recomendar(Long gestorId, Long id, Recomendacao recomendacao) {
        usuarioService.exigirPerfil(gestorId, PerfilAcesso.GESTOR);
        Contrato contrato = obterAtivo(id);
        if (!contrato.getGestorId().equals(gestorId)) {
            throw new IllegalStateException("Somente o gestor supervisor pode recomendar");
        }
        contrato.setRecomendacao(recomendacao);
        salvar();
        notificacaoService.notificarPerfil(PerfilAcesso.RH, "Contrato " + id + ": o gestor recomendou " + recomendacao);
        return contrato;
    }

    // UC11, acao prorrogar (fluxos 4a - RN04 e 4b - RN02)
    public Contrato prorrogar(Long rhId, Long id, LocalDate novaDataTermino, String motivo) {
        usuarioService.exigirPerfil(rhId, PerfilAcesso.RH);
        Contrato contrato = obterAtivo(id);
        if (!novaDataTermino.isAfter(contrato.getDataTermino())) {
            throw new IllegalArgumentException("A nova data deve ser depois do término atual (" + contrato.getDataTermino() + ")");
        }
        exigirAvaliacoesEmDia(contrato);
        Parametros parametros = parametrosService.obter();
        LocalDate dataMaxima = contrato.getDataInicio().plusMonths(parametros.getDuracaoMaximaMeses());
        if (novaDataTermino.isAfter(dataMaxima)) {
            throw new IllegalStateException("RN02: a prorrogação passa do limite do programa. Data máxima: " + dataMaxima);
        }
        contrato.setDataTermino(novaDataTermino);
        contrato.setMotivo(motivo);
        contrato.setStatus(StatusContrato.PRORROGADO);
        salvar();
        // o calendario de avaliacoes acompanha o novo periodo
        avaliacaoService.gerarCalendario(contrato, parametros.getPeriodicidadeAvaliacaoDias());
        informarPartes(contrato, "Contrato " + id + " prorrogado até " + novaDataTermino);
        return contrato;
    }

    // UC11, acao efetivar (fluxo 4c - MR5: a RN04 tambem vale para a efetivacao)
    public Contrato efetivar(Long rhId, Long id, String motivo) {
        usuarioService.exigirPerfil(rhId, PerfilAcesso.RH);
        Contrato contrato = obterAtivo(id);
        exigirAvaliacoesEmDia(contrato);
        contrato.setMotivo(motivo);
        contrato.setStatus(StatusContrato.EFETIVADO);
        salvar();
        informarPartes(contrato, "Contrato " + id + " efetivado");
        return contrato;
    }

    // UC11, acao desligar (fluxo A1: antes do termino, o motivo e obrigatorio)
    public Contrato encerrar(Long rhId, Long id, LocalDate data, String motivo) {
        usuarioService.exigirPerfil(rhId, PerfilAcesso.RH);
        Contrato contrato = obterAtivo(id);
        boolean antecipado = data.isBefore(contrato.getDataTermino());
        if (antecipado && (motivo == null || motivo.isBlank())) {
            throw new IllegalArgumentException("Desligamento antecipado exige motivo");
        }
        contrato.setDataTermino(data);
        contrato.setMotivo(motivo);
        contrato.setStatus(StatusContrato.ENCERRADO);
        salvar();
        informarPartes(contrato, "Contrato " + id + " encerrado em " + data);
        return contrato;
    }

    // RN04 (estendida pela MR5): avaliacao vencida e nao feita bloqueia prorrogar e efetivar
    private void exigirAvaliacoesEmDia(Contrato contrato) {
        List<Avaliacao> vencidas = avaliacaoService.listarVencidas(contrato.getId());
        if (!vencidas.isEmpty()) {
            List<String> datas = new ArrayList<>();
            for (Avaliacao avaliacao : vencidas) {
                datas.add("avaliação " + avaliacao.getId() + " (prevista " + avaliacao.getDataPrevista() + ")");
            }
            throw new IllegalStateException("RN04: existe avaliação pendente: " + String.join(", ", datas));
        }
    }

    private Contrato obterAtivo(Long id) {
        Contrato contrato = obter(id);
        if (!contrato.estaAtivo()) {
            throw new IllegalStateException("O contrato " + id + " não está em vigor (" + contrato.getStatus() + ")");
        }
        return contrato;
    }

    // Gestor, estudante e coordenador(es) da instituicao sao avisados
    private void informarPartes(Contrato contrato, String mensagem) {
        notificacaoService.notificar(contrato.getGestorId(), mensagem);
        notificacaoService.notificar(contrato.getEstudanteId(), mensagem);
        Usuario estudante = usuarioService.buscarPeloId(contrato.getEstudanteId());
        if (estudante != null) {
            for (Usuario coordenador : usuarioService.listarCoordenadoresDa(estudante.getInstituicao())) {
                notificacaoService.notificar(coordenador.getId(), mensagem);
            }
        }
    }

    private void carregar() {
        for (String[] c : csv.ler(ARQUIVO)) {
            Contrato contrato = new Contrato(Long.parseLong(c[0]), CsvService.numero(c[1]), Long.parseLong(c[2]),
                    Long.parseLong(c[3]), Long.parseLong(c[4]), CsvService.data(c[5]), CsvService.data(c[6]),
                    StatusContrato.valueOf(c[7]), CsvService.texto(c[8]),
                    c[9].isEmpty() ? null : Recomendacao.valueOf(c[9]));
            contratos.add(contrato);
            proximoId = Math.max(proximoId, contrato.getId() + 1);
        }
    }

    private void salvar() {
        List<String> linhas = new ArrayList<>();
        for (Contrato c : contratos) {
            linhas.add(CsvService.linha(c.getId(), c.getCandidaturaId(), c.getEstudanteId(), c.getVagaId(),
                    c.getGestorId(), c.getDataInicio(), c.getDataTermino(), c.getStatus(), c.getMotivo(),
                    c.getRecomendacao()));
        }
        csv.gravar(ARQUIVO, CABECALHO, linhas);
    }
}
