package br.com.infnet.estagio.service;

import br.com.infnet.estagio.model.AtividadePlano;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

// UC08 - Plano de atividades: cada vez que o gestor salva, nasce uma nova versao (as antigas ficam no historico)
@Service
public class PlanoService {
    private static final String ARQUIVO = "atividades_plano.csv";
    private static final String CABECALHO = "id;contratoId;versao;descricao;objetivo;inicio;fim";

    private final CsvService csv;
    private final List<AtividadePlano> atividades = new ArrayList<>();
    private Long proximoId = 1L;

    public PlanoService(CsvService csv) {
        this.csv = csv;
        for (String[] c : csv.ler(ARQUIVO)) {
            AtividadePlano a = new AtividadePlano(Long.parseLong(c[0]), Long.parseLong(c[1]), Integer.parseInt(c[2]),
                    c[3], CsvService.texto(c[4]), CsvService.data(c[5]), CsvService.data(c[6]));
            atividades.add(a);
            proximoId = Math.max(proximoId, a.getId() + 1);
        }
    }

    public int versaoAtual(Long contratoId) {
        int versao = 0;
        for (AtividadePlano a : atividades) {
            if (a.getContratoId().equals(contratoId) && a.getVersao() > versao) {
                versao = a.getVersao();
            }
        }
        return versao;
    }

    // UC08 passo 2 e UC12: atividades da versao vigente (lista vazia = ainda nao tem plano)
    public List<AtividadePlano> listarVigente(Long contratoId) {
        int versao = versaoAtual(contratoId);
        List<AtividadePlano> resultado = new ArrayList<>();
        for (AtividadePlano a : atividades) {
            if (a.getContratoId().equals(contratoId) && a.getVersao() == versao) {
                resultado.add(a);
            }
        }
        return resultado;
    }

    // UC08 passos 3 e 4: grava as atividades como a proxima versao
    public List<AtividadePlano> salvarNovaVersao(Long contratoId, List<AtividadePlano> novas) {
        int versao = versaoAtual(contratoId) + 1;
        for (AtividadePlano a : novas) {
            if (a.getFim().isBefore(a.getInicio())) {
                throw new IllegalArgumentException("A atividade '" + a.getDescricao() + "' termina antes de começar");
            }
        }
        for (AtividadePlano a : novas) {
            a.setId(proximoId++);
            a.setContratoId(contratoId);
            a.setVersao(versao);
            atividades.add(a);
        }
        salvar();
        return listarVigente(contratoId);
    }

    private void salvar() {
        List<String> linhas = new ArrayList<>();
        for (AtividadePlano a : atividades) {
            linhas.add(CsvService.linha(a.getId(), a.getContratoId(), a.getVersao(), a.getDescricao(),
                    a.getObjetivo(), a.getInicio(), a.getFim()));
        }
        csv.gravar(ARQUIVO, CABECALHO, linhas);
    }
}
