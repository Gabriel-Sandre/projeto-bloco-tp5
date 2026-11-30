package br.com.infnet.estagiocli;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static br.com.infnet.estagiocli.Console.*;

// Gestor da area: UC01, UC04, UC05, UC08, UC09 e UC11 (recomendacao)
public class MenuGestor extends Menu {

    public MenuGestor(ApiClient api, Map<?, ?> usuario) {
        super(api, usuario);
    }

    @Override
    protected String titulo() {
        return "Menu do Gestor";
    }

    @Override
    protected String[] opcoes() {
        return new String[]{
                "Solicitar abertura de vaga",          // 1
                "Listar vagas",                        // 2
                "Corrigir e reenviar vaga devolvida",  // 3
                "Candidatos de uma vaga",              // 4
                "Registrar resultado de etapa",        // 5
                "Agendar entrevista",                  // 6
                "Selecionar candidato",                // 7
                "Meus contratos (estagiários)",        // 8
                "Ver plano de atividades",             // 9
                "Salvar plano de atividades",          // 10
                "Avaliações pendentes",                // 11
                "Concluir avaliação",                  // 12
                "Recomendar fim do contrato",          // 13
                "Minhas notificações"                  // 14
        };
    }

    @Override
    protected void executar(int opcao) {
        switch (opcao) {
            case 1 -> imprimir(api.post("/vagas", lerDadosDaVaga()));
            case 2 -> imprimir(api.get("/vagas"));
            case 3 -> {
                Long id = lerNumero("Id da vaga devolvida");
                imprimir(api.put("/vagas/" + id, lerDadosDaVaga()));
            }
            case 4 -> listarCandidatos();
            case 5 -> registrarResultado();
            case 6 -> agendarEntrevista();
            case 7 -> selecionarCandidato();
            case 8 -> imprimir(api.get("/contratos"));
            case 9 -> verPlano();
            case 10 -> salvarPlano();
            case 11 -> imprimir(api.get("/avaliacoes/pendentes"));
            case 12 -> {
                Long id = lerNumero("Id da avaliação");
                Double nota = Double.parseDouble(lerTexto("Nota (0 a 10)").replace(",", "."));
                String comentarios = lerTexto("Comentários");
                imprimir(api.post("/avaliacoes/" + id + "/conclusao", mapa("nota", nota, "comentarios", comentarios)));
            }
            case 13 -> {
                Long id = lerNumero("Id do contrato");
                String recomendacao = lerTexto("Recomendação (PRORROGAR, DESLIGAR ou EFETIVAR)").toUpperCase();
                imprimir(api.post("/contratos/" + id + "/recomendacao", mapa("recomendacao", recomendacao)));
            }
            case 14 -> verNotificacoes();
        }
    }

    private Map<String, Object> lerDadosDaVaga() {
        return mapa("area", lerTexto("Área"),
                "atividades", lerTexto("Atividades previstas"),
                "cargaHoraria", lerNumero("Carga horária semanal"),
                "quantidade", lerNumero("Quantidade de vagas"),
                "requisitos", lerTexto("Requisitos de formação (cursos)"));
    }

    // UC08, passos 3 a 5: o gestor digita as atividades; a API grava como nova versao do plano
    private void salvarPlano() {
        Long contratoId = lerNumero("Id do contrato");
        List<Map<String, Object>> atividades = new ArrayList<>();
        System.out.println("  Digite as atividades (descrição vazia para terminar).");
        while (true) {
            String descricao = lerTexto("Descrição");
            if (descricao.isEmpty()) {
                break;
            }
            atividades.add(mapa("descricao", descricao,
                    "objetivo", lerTexto("Objetivo"),
                    "inicio", lerData("Início"),
                    "fim", lerData("Fim")));
        }
        imprimir(api.put("/contratos/" + contratoId + "/plano", mapa("atividades", atividades)));
    }
}
