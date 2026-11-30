package br.com.infnet.estagio.service;

import br.com.infnet.estagio.exception.NaoEncontradoException;
import br.com.infnet.estagio.model.Avaliacao;
import br.com.infnet.estagio.model.Contrato;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// Avaliacoes periodicas: calendario (UC07), RN04 (UC11) e conclusao pelo gestor (UC09)
@Service
public class AvaliacaoService {
    private static final String ARQUIVO = "avaliacoes.csv";
    private static final String CABECALHO = "id;contratoId;dataPrevista;dataRealizacao;nota;comentarios;atrasada";

    private final CsvService csv;
    private final List<Avaliacao> avaliacoes = new ArrayList<>();
    private Long proximoId = 1L;

    public AvaliacaoService(CsvService csv) {
        this.csv = csv;
        carregar();
        if (avaliacoes.isEmpty()) {
            // Avaliacoes do contrato de exemplo (contrato 1, iniciado ha 100 dias):
            // a primeira ja venceu e ainda nao foi feita, para mostrar a RN04 e os avisos do UC10
            LocalDate inicio = LocalDate.now().minusDays(100);
            incluir(new Avaliacao(null, 1L, inicio.plusDays(90), null, null, null, false));
            incluir(new Avaliacao(null, 1L, inicio.plusDays(180), null, null, null, false));
            salvar();
        }
    }

    public List<Avaliacao> listarTodas() {
        return avaliacoes;
    }

    public Avaliacao obter(Long id) {
        for (Avaliacao avaliacao : avaliacoes) {
            if (avaliacao.getId().equals(id)) {
                return avaliacao;
            }
        }
        throw new NaoEncontradoException("Avaliação " + id + " não encontrada");
    }

    public List<Avaliacao> listarDoContrato(Long contratoId) {
        List<Avaliacao> resultado = new ArrayList<>();
        for (Avaliacao avaliacao : avaliacoes) {
            if (avaliacao.getContratoId().equals(contratoId)) {
                resultado.add(avaliacao);
            }
        }
        return resultado;
    }

    // RN04: existe avaliacao cuja data ja chegou e que ainda nao foi feita?
    public List<Avaliacao> listarVencidas(Long contratoId) {
        List<Avaliacao> resultado = new ArrayList<>();
        for (Avaliacao avaliacao : listarDoContrato(contratoId)) {
            if (avaliacao.estaVencida(LocalDate.now())) {
                resultado.add(avaliacao);
            }
        }
        return resultado;
    }

    /**
     * UC07 passo 5 (e UC11 na prorrogacao): uma avaliacao a cada "periodicidade" dias,
     * do inicio ate o termino. Se a data ja existe para o contrato, nao cria de novo.
     */
    public void gerarCalendario(Contrato contrato, int periodicidadeDias) {
        LocalDate data = contrato.getDataInicio().plusDays(periodicidadeDias);
        while (!data.isAfter(contrato.getDataTermino())) {
            if (!existe(contrato.getId(), data)) {
                incluir(new Avaliacao(null, contrato.getId(), data, null, null, null, false));
            }
            data = data.plusDays(periodicidadeDias);
        }
        salvar();
    }

    // UC09, passos 3 a 5 (fluxo 4a: depois da data prevista, aceita mas marca como atrasada)
    public Avaliacao concluir(Avaliacao avaliacao, Double nota, String comentarios) {
        if (!avaliacao.estaPendente()) {
            throw new IllegalStateException("Essa avaliação já foi concluída em " + avaliacao.getDataRealizacao());
        }
        avaliacao.setNota(nota);
        avaliacao.setComentarios(comentarios);
        avaliacao.setDataRealizacao(LocalDate.now());
        avaliacao.setAtrasada(LocalDate.now().isAfter(avaliacao.getDataPrevista()));
        salvar();
        return avaliacao;
    }

    private boolean existe(Long contratoId, LocalDate data) {
        for (Avaliacao avaliacao : listarDoContrato(contratoId)) {
            if (avaliacao.getDataPrevista().equals(data)) {
                return true;
            }
        }
        return false;
    }

    private void incluir(Avaliacao avaliacao) {
        avaliacao.setId(proximoId++);
        avaliacoes.add(avaliacao);
    }

    private void carregar() {
        for (String[] c : csv.ler(ARQUIVO)) {
            Avaliacao a = new Avaliacao(Long.parseLong(c[0]), Long.parseLong(c[1]), CsvService.data(c[2]),
                    CsvService.data(c[3]), CsvService.decimal(c[4]), CsvService.texto(c[5]),
                    Boolean.parseBoolean(c[6]));
            avaliacoes.add(a);
            proximoId = Math.max(proximoId, a.getId() + 1);
        }
    }

    private void salvar() {
        List<String> linhas = new ArrayList<>();
        for (Avaliacao a : avaliacoes) {
            linhas.add(CsvService.linha(a.getId(), a.getContratoId(), a.getDataPrevista(), a.getDataRealizacao(),
                    a.getNota(), a.getComentarios(), a.isAtrasada()));
        }
        csv.gravar(ARQUIVO, CABECALHO, linhas);
    }
}
