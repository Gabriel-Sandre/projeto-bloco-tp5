package br.com.infnet.estagio.service;

import br.com.infnet.estagio.model.Parametros;
import br.com.infnet.estagio.model.PerfilAcesso;
import org.springframework.stereotype.Service;

import java.util.List;

// UC20 - Configurar parametros do programa
@Service
public class ParametrosService {
    private static final String ARQUIVO = "parametros.csv";
    private static final String CABECALHO =
            "duracaoMaximaMeses;periodicidadeAvaliacaoDias;antecedenciaAvisoDias;cargaHorariaMaxima";

    private final CsvService csv;
    private final UsuarioService usuarioService;
    private Parametros parametros;

    public ParametrosService(CsvService csv, UsuarioService usuarioService) {
        this.csv = csv;
        this.usuarioService = usuarioService;
        List<String[]> linhas = csv.ler(ARQUIVO);
        if (linhas.isEmpty()) {
            parametros = new Parametros(24, 90, 15, 30);
            salvar();
        } else {
            String[] c = linhas.get(0);
            parametros = new Parametros(Integer.parseInt(c[0]), Integer.parseInt(c[1]),
                    Integer.parseInt(c[2]), Integer.parseInt(c[3]));
        }
    }

    public Parametros obter() {
        return parametros;
    }

    // UC20, passos 3 a 5 (fluxo 4a: valor incoerente mantem os anteriores)
    public Parametros atualizar(Long usuarioId, Parametros novos) {
        usuarioService.exigirPerfil(usuarioId, PerfilAcesso.RH);
        if (novos.getPeriodicidadeAvaliacaoDias() > novos.getDuracaoMaximaMeses() * 30) {
            throw new IllegalArgumentException("A periodicidade das avaliações não pode passar da duração máxima do estágio");
        }
        parametros = novos;
        salvar();
        return parametros;
    }

    private void salvar() {
        csv.gravar(ARQUIVO, CABECALHO, List.of(CsvService.linha(parametros.getDuracaoMaximaMeses(),
                parametros.getPeriodicidadeAvaliacaoDias(), parametros.getAntecedenciaAvisoDias(),
                parametros.getCargaHorariaMaxima())));
    }
}
