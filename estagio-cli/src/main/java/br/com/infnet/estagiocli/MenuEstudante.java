package br.com.infnet.estagiocli;

import java.util.Map;

import static br.com.infnet.estagiocli.Console.*;

// Estudante: UC03, UC12 e UC19
public class MenuEstudante extends Menu {

    public MenuEstudante(ApiClient api, Map<?, ?> usuario) {
        super(api, usuario);
    }

    @Override
    protected String titulo() {
        return "Menu do Estudante";
    }

    @Override
    protected String[] opcoes() {
        return new String[]{
                "Consultar vagas abertas",   // 1
                "Candidatar-me a uma vaga",  // 2
                "Minhas candidaturas",       // 3
                "Desistir de candidatura",   // 4
                "Meu estágio",               // 5
                "Minhas notificações"        // 6
        };
    }

    @Override
    protected void executar(int opcao) {
        switch (opcao) {
            case 1 -> {
                String curso = lerTexto("Filtrar por curso (Enter para todos)");
                String uri = curso.isEmpty() ? "/vagas/abertas" : "/vagas/abertas?curso=" + curso;
                imprimir(api.get(uri));
            }
            case 2 -> imprimir(api.post("/candidaturas", mapa("vagaId", lerNumero("Id da vaga"))));
            case 3 -> imprimir(api.get("/candidaturas/minhas"));
            case 4 -> {
                Long id = lerNumero("Id da candidatura");
                if (lerSimNao("Confirma a desistência?")) {
                    imprimir(api.post("/candidaturas/" + id + "/desistir", mapa()));
                }
            }
            case 5 -> imprimir(api.get("/meu-estagio"));
            case 6 -> verNotificacoes();
        }
    }
}
