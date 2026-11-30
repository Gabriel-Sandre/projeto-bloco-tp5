package br.com.infnet.estagio.service;

import br.com.infnet.estagio.exception.NaoEncontradoException;
import br.com.infnet.estagio.model.PerfilAcesso;
import br.com.infnet.estagio.model.StatusVaga;
import br.com.infnet.estagio.model.Vaga;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// UC01 - Solicitar abertura de vaga, UC02 - Revisar e divulgar vaga, UC03 passo 2 - Consultar vagas
@Service
public class VagaService {
    private static final String ARQUIVO = "vagas.csv";
    private static final String CABECALHO =
            "id;area;atividades;cargaHoraria;quantidade;requisitos;gestorId;status;fimInscricoes;observacaoRh";

    private final CsvService csv;
    private final UsuarioService usuarioService;
    private final ParametrosService parametrosService;
    private final NotificacaoService notificacaoService;
    private final List<Vaga> vagas = new ArrayList<>();
    private Long proximoId = 1L;

    public VagaService(CsvService csv, UsuarioService usuarioService, ParametrosService parametrosService,
                       NotificacaoService notificacaoService) {
        this.csv = csv;
        this.usuarioService = usuarioService;
        this.parametrosService = parametrosService;
        this.notificacaoService = notificacaoService;
        carregar();
        if (vagas.isEmpty()) {
            incluir(new Vaga(null, "Tecnologia", "Apoio ao time de desenvolvimento backend", 30, 2,
                    "Engenharia de Software ou Sistemas de Informacao", 2L, StatusVaga.DIVULGADA,
                    LocalDate.now().plusDays(20), null));
            incluir(new Vaga(null, "Recursos Humanos", "Apoio no recrutamento de novos funcionarios", 20, 1,
                    "Psicologia ou Administracao", 3L, StatusVaga.AGUARDANDO_REVISAO, null, null));
            salvar();
        }
    }

    public List<Vaga> listarTodas() {
        return vagas;
    }

    public List<Vaga> filtrarPorStatus(StatusVaga status) {
        List<Vaga> resultado = new ArrayList<>();
        for (Vaga vaga : vagas) {
            if (vaga.getStatus().equals(status)) {
                resultado.add(vaga);
            }
        }
        return resultado;
    }

    public Vaga buscarPeloId(Long id) {
        for (Vaga vaga : vagas) {
            if (vaga.getId().equals(id)) {
                return vaga;
            }
        }
        return null;
    }

    public Vaga obter(Long id) {
        Vaga vaga = buscarPeloId(id);
        if (vaga == null) {
            throw new NaoEncontradoException("Vaga " + id + " não encontrada");
        }
        return vaga;
    }

    // UC03 passo 7 (fluxo 7b): divulgada e ainda dentro do periodo de inscricoes
    public boolean inscricoesAbertas(Vaga vaga) {
        return vaga.getStatus() == StatusVaga.DIVULGADA
                && vaga.getFimInscricoes() != null
                && !LocalDate.now().isAfter(vaga.getFimInscricoes());
    }

    // UC03 passo 2: vagas abertas, com filtros opcionais por area e curso
    public List<Vaga> listarAbertas(String area, String curso) {
        List<Vaga> resultado = new ArrayList<>();
        for (Vaga vaga : vagas) {
            boolean areaOk = area == null || vaga.getArea().equalsIgnoreCase(area);
            boolean cursoOk = curso == null || vaga.getRequisitos().toLowerCase().contains(curso.toLowerCase());
            if (inscricoesAbertas(vaga) && areaOk && cursoOk) {
                resultado.add(vaga);
            }
        }
        return resultado;
    }

    // UC01, passos 3 a 5 (fluxo 4a: carga horaria acima da politica do programa)
    public Vaga solicitar(Long gestorId, Vaga vaga) {
        usuarioService.exigirPerfil(gestorId, PerfilAcesso.GESTOR);
        validarCargaHoraria(vaga);
        vaga.setGestorId(gestorId);
        vaga.setStatus(StatusVaga.AGUARDANDO_REVISAO);
        vaga.setFimInscricoes(null);
        vaga.setObservacaoRh(null);
        incluir(vaga);
        salvar();
        notificacaoService.notificarPerfil(PerfilAcesso.RH, "Nova vaga " + vaga.getId() + " aguardando revisão");
        return vaga;
    }

    // UC01, fluxo 5a: o gestor corrige a vaga devolvida pelo RH e reenvia
    public Vaga reenviar(Long gestorId, Long id, Vaga entrada) {
        usuarioService.exigirPerfil(gestorId, PerfilAcesso.GESTOR);
        Vaga vaga = obter(id);
        if (!vaga.getGestorId().equals(gestorId)) {
            throw new IllegalStateException("Somente o gestor que solicitou pode alterar a vaga");
        }
        if (vaga.getStatus() != StatusVaga.DEVOLVIDA) {
            throw new IllegalStateException("Só uma vaga devolvida pelo RH pode ser reenviada");
        }
        validarCargaHoraria(entrada);
        vaga.setArea(entrada.getArea());
        vaga.setAtividades(entrada.getAtividades());
        vaga.setCargaHoraria(entrada.getCargaHoraria());
        vaga.setQuantidade(entrada.getQuantidade());
        vaga.setRequisitos(entrada.getRequisitos());
        vaga.setStatus(StatusVaga.AGUARDANDO_REVISAO);
        salvar();
        return vaga;
    }

    // UC02, passos 3 a 5: aprova e divulga
    public Vaga divulgar(Long rhId, Long id, LocalDate fimInscricoes) {
        usuarioService.exigirPerfil(rhId, PerfilAcesso.RH);
        Vaga vaga = obterAguardandoRevisao(id);
        vaga.setFimInscricoes(fimInscricoes);
        vaga.setStatus(StatusVaga.DIVULGADA);
        salvar();
        notificacaoService.notificar(vaga.getGestorId(), "Sua vaga " + id + " foi divulgada até " + fimInscricoes);
        return vaga;
    }

    // UC02, fluxo 4a: devolve ao gestor com observacao
    public Vaga devolver(Long rhId, Long id, String observacao) {
        usuarioService.exigirPerfil(rhId, PerfilAcesso.RH);
        Vaga vaga = obterAguardandoRevisao(id);
        vaga.setObservacaoRh(observacao);
        vaga.setStatus(StatusVaga.DEVOLVIDA);
        salvar();
        notificacaoService.notificar(vaga.getGestorId(), "Sua vaga " + id + " foi devolvida: " + observacao);
        return vaga;
    }

    // UC02, fluxo 4b: cancela com motivo
    public Vaga cancelar(Long rhId, Long id, String motivo) {
        usuarioService.exigirPerfil(rhId, PerfilAcesso.RH);
        Vaga vaga = obterAguardandoRevisao(id);
        vaga.setObservacaoRh(motivo);
        vaga.setStatus(StatusVaga.CANCELADA);
        salvar();
        notificacaoService.notificar(vaga.getGestorId(), "Sua vaga " + id + " foi cancelada: " + motivo);
        return vaga;
    }

    // UC07, pos-condicao: vaga marcada como preenchida
    public void marcarPreenchida(Long id) {
        obter(id).setStatus(StatusVaga.PREENCHIDA);
        salvar();
    }

    private void validarCargaHoraria(Vaga vaga) {
        int maxima = parametrosService.obter().getCargaHorariaMaxima();
        if (vaga.getCargaHoraria() > maxima) {
            throw new IllegalArgumentException("A carga horária passa do máximo de " + maxima + "h do programa");
        }
    }

    private Vaga obterAguardandoRevisao(Long id) {
        Vaga vaga = obter(id);
        if (vaga.getStatus() != StatusVaga.AGUARDANDO_REVISAO) {
            throw new IllegalStateException("A vaga " + id + " não está aguardando revisão (status " + vaga.getStatus() + ")");
        }
        return vaga;
    }

    private void incluir(Vaga vaga) {
        vaga.setId(proximoId++);
        vagas.add(vaga);
    }

    private void carregar() {
        for (String[] c : csv.ler(ARQUIVO)) {
            Vaga vaga = new Vaga(Long.parseLong(c[0]), c[1], c[2], Integer.parseInt(c[3]), Integer.parseInt(c[4]),
                    c[5], CsvService.numero(c[6]), StatusVaga.valueOf(c[7]), CsvService.data(c[8]),
                    CsvService.texto(c[9]));
            vagas.add(vaga);
            proximoId = Math.max(proximoId, vaga.getId() + 1);
        }
    }

    private void salvar() {
        List<String> linhas = new ArrayList<>();
        for (Vaga v : vagas) {
            linhas.add(CsvService.linha(v.getId(), v.getArea(), v.getAtividades(), v.getCargaHoraria(),
                    v.getQuantidade(), v.getRequisitos(), v.getGestorId(), v.getStatus(), v.getFimInscricoes(),
                    v.getObservacaoRh()));
        }
        csv.gravar(ARQUIVO, CABECALHO, linhas);
    }
}
