package br.com.infnet.estagiocli;

import java.util.Map;

import static br.com.infnet.estagiocli.Console.*;

// Analista de RH: UC02, UC04, UC05, UC06, UC07, UC10, UC11, UC13, UC14 e UC20
public class MenuRh extends Menu {

    public MenuRh(ApiClient api, Map<?, ?> usuario) {
        super(api, usuario);
    }

    @Override
    protected String titulo() {
        return "Menu do RH";
    }

    @Override
    protected String[] opcoes() {
        return new String[]{
                "Vagas aguardando revisão",                 // 1
                "Divulgar vaga",                            // 2
                "Devolver vaga ao gestor",                  // 3
                "Cancelar vaga",                            // 4
                "Candidatos de uma vaga",                   // 5
                "Registrar resultado de etapa",             // 6
                "Agendar entrevista",                       // 7
                "Selecionar candidato",                     // 8
                "Pedir confirmação de vínculo à instituição", // 9
                "Registrar contratação",                    // 10
                "Listar contratos",                         // 11
                "Prorrogar contrato",                       // 12
                "Efetivar contrato",                        // 13
                "Encerrar contrato",                        // 14
                "Verificar prazos (gera os avisos)",        // 15
                "Relatório consolidado do programa",        // 16
                "Relatório para a instituição de ensino",   // 17
                "Ver parâmetros do programa",               // 18
                "Alterar parâmetros do programa",           // 19
                "Listar usuários",                          // 20
                "Cadastrar usuário",                        // 21
                "Remover usuário",                          // 22
                "Minhas notificações"                       // 23
        };
    }

    @Override
    protected void executar(int opcao) {
        switch (opcao) {
            case 1 -> imprimir(api.get("/vagas?status=AGUARDANDO_REVISAO"));
            case 2 -> {
                Long id = lerNumero("Id da vaga");
                String fim = lerData("Fim das inscrições");
                imprimir(api.post("/vagas/" + id + "/divulgar", mapa("fimInscricoes", fim)));
            }
            case 3 -> {
                Long id = lerNumero("Id da vaga");
                imprimir(api.post("/vagas/" + id + "/devolver", mapa("motivo", lerTexto("Observações"))));
            }
            case 4 -> {
                Long id = lerNumero("Id da vaga");
                imprimir(api.post("/vagas/" + id + "/cancelar", mapa("motivo", lerTexto("Motivo"))));
            }
            case 5 -> listarCandidatos();
            case 6 -> registrarResultado();
            case 7 -> agendarEntrevista();
            case 8 -> selecionarCandidato();
            case 9 -> {
                Long id = lerNumero("Id da candidatura");
                imprimir(api.post("/candidaturas/" + id + "/vinculo", mapa()));
            }
            case 10 -> {
                Long candidaturaId = lerNumero("Id da candidatura");
                String inicio = lerData("Data de início");
                String termino = lerData("Data de término prevista");
                imprimir(api.post("/contratos", mapa("candidaturaId", candidaturaId, "dataInicio", inicio,
                        "dataTermino", termino)));
            }
            case 11 -> imprimir(api.get("/contratos"));
            case 12 -> {
                Long id = lerNumero("Id do contrato");
                String novaData = lerData("Nova data de término");
                String motivo = lerTexto("Motivo");
                imprimir(api.post("/contratos/" + id + "/prorrogacao", mapa("novaDataTermino", novaData, "motivo", motivo)));
            }
            case 13 -> {
                Long id = lerNumero("Id do contrato");
                imprimir(api.post("/contratos/" + id + "/efetivacao", mapa("motivo", lerTexto("Motivo"))));
            }
            case 14 -> {
                Long id = lerNumero("Id do contrato");
                String data = lerData("Data do encerramento");
                String motivo = lerTexto("Motivo (obrigatório se for antes do término)");
                imprimir(api.post("/contratos/" + id + "/encerramento", mapa("data", data, "motivo", motivo)));
            }
            case 15 -> imprimir(api.post("/notificacoes/verificar-prazos", mapa()));
            case 16 -> imprimir(api.get("/relatorios/consolidado"));
            case 17 -> {
                String instituicao = lerTexto("Nome da instituição");
                imprimir(api.get("/relatorios/instituicao?nome=" + instituicao)); // o RestClient codifica os espacos
            }
            case 18 -> imprimir(api.get("/parametros"));
            case 19 -> imprimir(api.put("/parametros", mapa(
                    "duracaoMaximaMeses", lerNumero("Duração máxima do estágio (meses)"),
                    "periodicidadeAvaliacaoDias", lerNumero("Periodicidade das avaliações (dias)"),
                    "antecedenciaAvisoDias", lerNumero("Antecedência dos avisos (dias)"),
                    "cargaHorariaMaxima", lerNumero("Carga horária semanal máxima"))));
            case 20 -> imprimir(api.get("/usuarios"));
            case 21 -> cadastrarUsuario();
            case 22 -> {
                api.delete("/usuarios/" + lerNumero("Id do usuário"));
                System.out.println("  Usuário removido.");
            }
            case 23 -> verNotificacoes();
        }
    }

    private void cadastrarUsuario() {
        String perfil = lerTexto("Perfil (RH, GESTOR ou COORDENADOR)").toUpperCase();
        String nome = lerTexto("Nome");
        String email = lerTexto("Email");
        String senha = lerTexto("Senha inicial");
        String instituicao = null;
        String area = null;
        if (perfil.equals("COORDENADOR")) {
            instituicao = lerTexto("Instituição de ensino");
        } else {
            area = lerTexto("Área");
        }
        imprimir(api.post("/usuarios", mapa("nome", nome, "email", email, "senha", senha, "perfil", perfil,
                "instituicao", instituicao, "area", area)));
    }
}
