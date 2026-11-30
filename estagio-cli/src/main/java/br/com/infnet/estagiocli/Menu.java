package br.com.infnet.estagiocli;

import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;

import java.util.Map;

import static br.com.infnet.estagiocli.Console.*;

/**
 * Classe ABSTRATA (bloco 1, aulas 15 e 16): o laco do menu e o tratamento de erro ficam aqui,
 * uma vez so. Cada perfil (RH, gestor, estudante, coordenador) e uma subclasse que diz
 * quais sao as suas opcoes e o que cada uma faz. Polimorfismo: o Main so chama abrir().
 */
public abstract class Menu {
    protected final ApiClient api;
    protected final Map<?, ?> usuario;

    public Menu(ApiClient api, Map<?, ?> usuario) {
        this.api = api;
        this.usuario = usuario;
    }

    protected abstract String titulo();

    protected abstract String[] opcoes();

    protected abstract void executar(int opcao);

    public void abrir() {
        while (true) {
            System.out.println();
            System.out.println("=== " + titulo() + " - " + usuario.get("nome") + " ===");
            String[] opcoes = opcoes();
            for (int i = 0; i < opcoes.length; i++) {
                System.out.println((i + 1) + " - " + opcoes[i]);
            }
            System.out.println("0 - Sair");
            int escolha = lerNumero("Opção").intValue();
            if (escolha == 0) {
                return;
            }
            if (escolha < 0 || escolha > opcoes.length) {
                System.out.println("  Opção inválida.");
                continue;
            }
            try {
                executar(escolha);
            } catch (RestClientResponseException e) {
                // a API recusou: mostra a mensagem da regra de negocio
                System.out.println("  ERRO: " + ApiClient.mensagemDeErro(e));
            } catch (ResourceAccessException e) {
                System.out.println("  A API não está respondendo. Ela está rodando em http://localhost:8080?");
            }
        }
    }

    // ---- acoes que mais de um perfil usa ----

    protected void verNotificacoes() {
        imprimir(api.get("/notificacoes"));
    }

    protected void listarCandidatos() {
        Long vagaId = lerNumero("Id da vaga");
        imprimir(api.get("/candidaturas?vagaId=" + vagaId));
    }

    // UC04, passos 3 e 4
    protected void registrarResultado() {
        Long id = lerNumero("Id da candidatura");
        boolean aprovado = lerSimNao("Aprovado nesta etapa?");
        String observacao = lerTexto("Observação");
        imprimir(api.post("/candidaturas/" + id + "/resultado", mapa("aprovado", aprovado, "observacao", observacao)));
    }

    // UC04, passo 5
    protected void selecionarCandidato() {
        Long id = lerNumero("Id da candidatura");
        imprimir(api.post("/candidaturas/" + id + "/selecionar", mapa()));
    }

    // UC05
    protected void agendarEntrevista() {
        Long candidaturaId = lerNumero("Id da candidatura");
        String dataHora = lerDataHora("Data e hora");
        String formato = lerTexto("Formato (PRESENCIAL ou ONLINE)").toUpperCase();
        String local = lerTexto("Local ou link");
        imprimir(api.post("/entrevistas", mapa("candidaturaId", candidaturaId, "dataHora", dataHora,
                "formato", formato, "local", local)));
    }

    // UC08, passo 2
    protected void verPlano() {
        Long contratoId = lerNumero("Id do contrato");
        imprimir(api.get("/contratos/" + contratoId + "/plano"));
    }
}
