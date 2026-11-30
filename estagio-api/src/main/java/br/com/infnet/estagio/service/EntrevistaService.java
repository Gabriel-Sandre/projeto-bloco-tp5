package br.com.infnet.estagio.service;

import br.com.infnet.estagio.model.*;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

// UC05 - Agendar entrevista
@Service
public class EntrevistaService {
    private static final String ARQUIVO = "entrevistas.csv";
    private static final String CABECALHO = "id;candidaturaId;dataHora;formato;local;entrevistadorId";
    private static final long DURACAO_MINUTOS = 60;

    private final CsvService csv;
    private final UsuarioService usuarioService;
    private final CandidaturaService candidaturaService;
    private final NotificacaoService notificacaoService;
    private final List<Entrevista> entrevistas = new ArrayList<>();
    private Long proximoId = 1L;

    public EntrevistaService(CsvService csv, UsuarioService usuarioService, CandidaturaService candidaturaService,
                             NotificacaoService notificacaoService) {
        this.csv = csv;
        this.usuarioService = usuarioService;
        this.candidaturaService = candidaturaService;
        this.notificacaoService = notificacaoService;
        for (String[] c : csv.ler(ARQUIVO)) {
            Entrevista e = new Entrevista(Long.parseLong(c[0]), Long.parseLong(c[1]), CsvService.dataHora(c[2]),
                    FormatoEntrevista.valueOf(c[3]), c[4], Long.parseLong(c[5]));
            entrevistas.add(e);
            proximoId = Math.max(proximoId, e.getId() + 1);
        }
    }

    public List<Entrevista> listarDaCandidatura(Long candidaturaId) {
        List<Entrevista> resultado = new ArrayList<>();
        for (Entrevista entrevista : entrevistas) {
            if (entrevista.getCandidaturaId().equals(candidaturaId)) {
                resultado.add(entrevista);
            }
        }
        return resultado;
    }

    // UC05, passos 1 a 5 (fluxo 4a: choque de horario com outra entrevista do mesmo entrevistador)
    public Entrevista agendar(Long usuarioId, Entrevista entrevista) {
        usuarioService.exigirPerfil(usuarioId, PerfilAcesso.RH, PerfilAcesso.GESTOR);
        Candidatura candidatura = candidaturaService.obter(entrevista.getCandidaturaId());
        if (candidatura.getStatus() != StatusCandidatura.EM_ENTREVISTA) {
            throw new IllegalStateException("A candidatura não está na etapa de entrevista (" + candidatura.getStatus() + ")");
        }
        for (Entrevista marcada : entrevistas) {
            long minutos = Math.abs(Duration.between(marcada.getDataHora(), entrevista.getDataHora()).toMinutes());
            if (marcada.getEntrevistadorId().equals(usuarioId) && minutos < DURACAO_MINUTOS) {
                throw new IllegalStateException("Conflito de horário com a entrevista " + marcada.getId()
                        + " marcada para " + marcada.getDataHora());
            }
        }
        entrevista.setId(proximoId++);
        entrevista.setEntrevistadorId(usuarioId);
        entrevistas.add(entrevista);
        salvar();
        notificacaoService.notificar(candidatura.getEstudanteId(), "Entrevista marcada para " + entrevista.getDataHora()
                + " (" + entrevista.getFormato() + ", " + entrevista.getLocal() + ")");
        return entrevista;
    }

    private void salvar() {
        List<String> linhas = new ArrayList<>();
        for (Entrevista e : entrevistas) {
            linhas.add(CsvService.linha(e.getId(), e.getCandidaturaId(), e.getDataHora(), e.getFormato(),
                    e.getLocal(), e.getEntrevistadorId()));
        }
        csv.gravar(ARQUIVO, CABECALHO, linhas);
    }
}
