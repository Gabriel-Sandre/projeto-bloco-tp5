package br.com.infnet.estagio.service;

import br.com.infnet.estagio.exception.NaoEncontradoException;
import br.com.infnet.estagio.model.*;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * UC03 - Candidatar-se (revisado pela MR4), UC04 - Acompanhar processo seletivo,
 * UC06 - Confirmar vinculo com a IE e UC19 - Desistir de candidatura.
 */
@Service
public class CandidaturaService {
    private static final String ARQUIVO = "candidaturas.csv";
    private static final String CABECALHO =
            "id;vagaId;estudanteId;data;status;observacao;dataDesistencia;statusVinculo;motivoVinculo";

    private final CsvService csv;
    private final UsuarioService usuarioService;
    private final VagaService vagaService;
    private final ContratoService contratoService;
    private final NotificacaoService notificacaoService;
    private final List<Candidatura> candidaturas = new ArrayList<>();
    private Long proximoId = 1L;

    public CandidaturaService(CsvService csv, UsuarioService usuarioService, VagaService vagaService,
                              ContratoService contratoService, NotificacaoService notificacaoService) {
        this.csv = csv;
        this.usuarioService = usuarioService;
        this.vagaService = vagaService;
        this.contratoService = contratoService;
        this.notificacaoService = notificacaoService;
        carregar();
        if (candidaturas.isEmpty()) {
            // Ana ja foi selecionada e contratada (contrato 1); Bruno acabou de se inscrever
            incluir(new Candidatura(null, 1L, 6L, LocalDate.now().minusDays(130), StatusCandidatura.SELECIONADO,
                    "Aprovada na entrevista", null, StatusVinculo.CONFIRMADO, null));
            incluir(new Candidatura(null, 1L, 7L, LocalDate.now().minusDays(2), StatusCandidatura.INSCRITO,
                    null, null, StatusVinculo.NAO_SOLICITADO, null));
            salvar();
        }
    }

    public Candidatura obter(Long id) {
        for (Candidatura candidatura : candidaturas) {
            if (candidatura.getId().equals(id)) {
                return candidatura;
            }
        }
        throw new NaoEncontradoException("Candidatura " + id + " não encontrada");
    }

    public List<Candidatura> listarTodas() {
        return candidaturas;
    }

    // UC04, passo 2: candidatos de uma vaga (RH ou gestor)
    public List<Candidatura> listarDaVaga(Long usuarioId, Long vagaId) {
        usuarioService.exigirPerfil(usuarioId, PerfilAcesso.RH, PerfilAcesso.GESTOR);
        List<Candidatura> resultado = new ArrayList<>();
        for (Candidatura candidatura : candidaturas) {
            if (candidatura.getVagaId().equals(vagaId)) {
                resultado.add(candidatura);
            }
        }
        return resultado;
    }

    // UC19 passo 1 e UC12 fluxo 2a: "Minhas candidaturas"
    public List<Candidatura> listarDoEstudante(Long estudanteId) {
        List<Candidatura> resultado = new ArrayList<>();
        for (Candidatura candidatura : candidaturas) {
            if (candidatura.getEstudanteId().equals(estudanteId)) {
                resultado.add(candidatura);
            }
        }
        return resultado;
    }

    // UC03, passos 3 a 8 (fluxos 4a - MR4/RN01, 7a - repetida e 7b - inscricoes encerradas)
    public Candidatura candidatar(Long estudanteId, Long vagaId) {
        usuarioService.exigirPerfil(estudanteId, PerfilAcesso.ESTUDANTE);
        Vaga vaga = vagaService.obter(vagaId);
        if (contratoService.possuiContratoAtivo(estudanteId)) {
            throw new IllegalStateException("RN01: você tem contrato de estágio ativo. A candidatura só pode ser enviada depois que ele terminar");
        }
        for (Candidatura candidatura : listarDoEstudante(estudanteId)) {
            if (candidatura.getVagaId().equals(vagaId)) {
                throw new IllegalArgumentException("Você já é candidato nesta vaga (candidatura " + candidatura.getId() + ")");
            }
        }
        if (!vagaService.inscricoesAbertas(vaga)) {
            throw new IllegalStateException("As inscrições da vaga " + vagaId + " estão encerradas");
        }
        Candidatura nova = new Candidatura(null, vagaId, estudanteId, LocalDate.now(), StatusCandidatura.INSCRITO,
                null, null, StatusVinculo.NAO_SOLICITADO, null);
        incluir(nova);
        salvar();
        notificacaoService.notificar(vaga.getGestorId(), "Nova candidatura " + nova.getId() + " na vaga " + vagaId);
        return nova;
    }

    /**
     * UC04, passos 3 e 4 (fluxo 3b): aprovado avanca INSCRITO -> EM_TRIAGEM -> EM_ENTREVISTA;
     * reprovado encerra como NAO_SELECIONADO e o estudante recebe o retorno padrao.
     */
    public Candidatura registrarResultado(Long usuarioId, Long id, boolean aprovado, String observacao) {
        usuarioService.exigirPerfil(usuarioId, PerfilAcesso.RH, PerfilAcesso.GESTOR);
        Candidatura candidatura = obterEmAndamento(id);
        candidatura.setObservacao(observacao);
        if (!aprovado) {
            candidatura.setStatus(StatusCandidatura.NAO_SELECIONADO);
            notificacaoService.notificar(candidatura.getEstudanteId(),
                    "Obrigado por participar. Nesta vaga o processo não seguirá com a sua candidatura");
        } else if (candidatura.getStatus() == StatusCandidatura.INSCRITO) {
            candidatura.setStatus(StatusCandidatura.EM_TRIAGEM);
        } else if (candidatura.getStatus() == StatusCandidatura.EM_TRIAGEM) {
            candidatura.setStatus(StatusCandidatura.EM_ENTREVISTA);
        }
        salvar();
        return candidatura;
    }

    // UC04, passo 5 (fluxo 5a - RN01: quem tem contrato ativo nao pode ser selecionado)
    public Candidatura selecionar(Long usuarioId, Long id) {
        usuarioService.exigirPerfil(usuarioId, PerfilAcesso.RH, PerfilAcesso.GESTOR);
        Candidatura candidatura = obterEmAndamento(id);
        if (contratoService.possuiContratoAtivo(candidatura.getEstudanteId())) {
            throw new IllegalStateException("RN01: o candidato tem contrato ativo e não pode ser selecionado");
        }
        candidatura.setStatus(StatusCandidatura.SELECIONADO);
        salvar();
        notificacaoService.notificar(candidatura.getEstudanteId(), "Você foi selecionado(a) para a vaga " + candidatura.getVagaId());
        return candidatura;
    }

    // UC19 (fluxo 3a: ja decidida, nao da mais para desistir)
    public Candidatura desistir(Long estudanteId, Long id) {
        usuarioService.exigirPerfil(estudanteId, PerfilAcesso.ESTUDANTE);
        Candidatura candidatura = obter(id);
        if (!candidatura.getEstudanteId().equals(estudanteId)) {
            throw new IllegalStateException("Essa candidatura não é sua");
        }
        if (!estaEmAndamento(candidatura)) {
            throw new IllegalStateException("A candidatura já foi decidida (" + candidatura.getStatus() + ")");
        }
        candidatura.setStatus(StatusCandidatura.DESISTENTE);
        candidatura.setDataDesistencia(LocalDate.now());
        salvar();
        return candidatura;
    }

    // UC06, passos 1 e 2: o RH pede a confirmacao ao coordenador da instituicao do estudante
    public Candidatura solicitarVinculo(Long rhId, Long id) {
        usuarioService.exigirPerfil(rhId, PerfilAcesso.RH);
        Candidatura candidatura = obter(id);
        if (candidatura.getStatus() != StatusCandidatura.SELECIONADO) {
            throw new IllegalStateException("Só é possível pedir a confirmação de um candidato selecionado");
        }
        Usuario estudante = usuarioService.obter(candidatura.getEstudanteId());
        List<Usuario> coordenadores = usuarioService.listarCoordenadoresDa(estudante.getInstituicao());
        if (coordenadores.isEmpty()) {
            throw new IllegalStateException("A instituição " + estudante.getInstituicao() + " não tem coordenador cadastrado");
        }
        candidatura.setStatusVinculo(StatusVinculo.PENDENTE);
        candidatura.setMotivoVinculo(null);
        salvar();
        for (Usuario coordenador : coordenadores) {
            notificacaoService.notificar(coordenador.getId(),
                    "Confirme o vínculo de " + estudante.getNome() + " (candidatura " + id + ")");
        }
        return candidatura;
    }

    // UC06: pedidos pendentes para o coordenador logado
    public List<Candidatura> listarVinculosPendentes(Long coordenadorId) {
        Usuario coordenador = usuarioService.exigirPerfil(coordenadorId, PerfilAcesso.COORDENADOR);
        List<Candidatura> resultado = new ArrayList<>();
        for (Candidatura candidatura : candidaturas) {
            Usuario estudante = usuarioService.buscarPeloId(candidatura.getEstudanteId());
            if (candidatura.getStatusVinculo() == StatusVinculo.PENDENTE && estudante != null
                    && estudante.getInstituicao().equalsIgnoreCase(coordenador.getInstituicao())) {
                resultado.add(candidatura);
            }
        }
        return resultado;
    }

    // UC06, passos 3 a 5 (fluxo 4a: recusa com motivo bloqueia a contratacao)
    public Candidatura responderVinculo(Long coordenadorId, Long id, boolean confirmado, String motivo) {
        Usuario coordenador = usuarioService.exigirPerfil(coordenadorId, PerfilAcesso.COORDENADOR);
        Candidatura candidatura = obter(id);
        Usuario estudante = usuarioService.obter(candidatura.getEstudanteId());
        if (!estudante.getInstituicao().equalsIgnoreCase(coordenador.getInstituicao())) {
            throw new IllegalStateException("Esse estudante não é da sua instituição");
        }
        if (candidatura.getStatusVinculo() != StatusVinculo.PENDENTE) {
            throw new IllegalStateException("Não há pedido de confirmação pendente para essa candidatura");
        }
        if (!confirmado && (motivo == null || motivo.isBlank())) {
            throw new IllegalArgumentException("Informe o motivo da recusa");
        }
        candidatura.setStatusVinculo(confirmado ? StatusVinculo.CONFIRMADO : StatusVinculo.RECUSADO);
        candidatura.setMotivoVinculo(motivo);
        salvar();
        notificacaoService.notificarPerfil(PerfilAcesso.RH, "Vínculo da candidatura " + id + ": "
                + candidatura.getStatusVinculo() + (confirmado ? "" : " (" + motivo + ")"));
        return candidatura;
    }

    public boolean estaEmAndamento(Candidatura candidatura) {
        return candidatura.getStatus() == StatusCandidatura.INSCRITO
                || candidatura.getStatus() == StatusCandidatura.EM_TRIAGEM
                || candidatura.getStatus() == StatusCandidatura.EM_ENTREVISTA;
    }

    private Candidatura obterEmAndamento(Long id) {
        Candidatura candidatura = obter(id);
        if (!estaEmAndamento(candidatura)) {
            throw new IllegalStateException("A candidatura " + id + " já foi decidida (" + candidatura.getStatus() + ")");
        }
        return candidatura;
    }

    private void incluir(Candidatura candidatura) {
        candidatura.setId(proximoId++);
        candidaturas.add(candidatura);
    }

    private void carregar() {
        for (String[] c : csv.ler(ARQUIVO)) {
            Candidatura candidatura = new Candidatura(Long.parseLong(c[0]), Long.parseLong(c[1]), Long.parseLong(c[2]),
                    CsvService.data(c[3]), StatusCandidatura.valueOf(c[4]), CsvService.texto(c[5]),
                    CsvService.data(c[6]), StatusVinculo.valueOf(c[7]), CsvService.texto(c[8]));
            candidaturas.add(candidatura);
            proximoId = Math.max(proximoId, candidatura.getId() + 1);
        }
    }

    private void salvar() {
        List<String> linhas = new ArrayList<>();
        for (Candidatura c : candidaturas) {
            linhas.add(CsvService.linha(c.getId(), c.getVagaId(), c.getEstudanteId(), c.getData(), c.getStatus(),
                    c.getObservacao(), c.getDataDesistencia(), c.getStatusVinculo(), c.getMotivoVinculo()));
        }
        csv.gravar(ARQUIVO, CABECALHO, linhas);
    }
}
