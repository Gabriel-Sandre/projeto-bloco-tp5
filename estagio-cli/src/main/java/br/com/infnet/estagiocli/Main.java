package br.com.infnet.estagiocli;

import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;

import java.util.Map;

import static br.com.infnet.estagiocli.Console.*;

/**
 * Interface de linha de comando do Sistema de Gestao de Programas de Estagio.
 * Ela nao tem regra de negocio: le o teclado, chama a API REST (estagio-api) e mostra a resposta.
 * Antes de rodar, suba a API (EstagioApiApplication) na porta 8080.
 */
public class Main {

    public static void main(String[] args) {
        ApiClient api = new ApiClient("http://localhost:8080");
        System.out.println("=====================================================");
        System.out.println(" Sistema de Gestão de Programas de Estágio (TP5)");
        System.out.println("=====================================================");

        while (true) {
            System.out.println();
            System.out.println("1 - Entrar");
            System.out.println("2 - Sou estudante e quero me cadastrar");
            System.out.println("0 - Sair");
            int escolha = lerNumero("Opção").intValue();
            try {
                if (escolha == 0) {
                    System.out.println("Até logo!");
                    return;
                } else if (escolha == 1) {
                    entrar(api);
                } else if (escolha == 2) {
                    cadastrarEstudante(api);
                }
            } catch (RestClientResponseException e) {
                System.out.println("  ERRO: " + ApiClient.mensagemDeErro(e));
            } catch (ResourceAccessException e) {
                System.out.println("  A API não está respondendo. Suba o estagio-api antes (porta 8080).");
            }
        }
    }

    // UC14: login. O perfil decide qual menu abre (polimorfismo: todos sao um Menu)
    private static void entrar(ApiClient api) {
        String email = lerTexto("Email");
        String senha = lerTexto("Senha");
        Map<?, ?> usuario = (Map<?, ?>) api.post("/login", mapa("email", email, "senha", senha));
        api.setUsuarioId(((Number) usuario.get("id")).longValue());

        Menu menu = switch ((String) usuario.get("perfil")) {
            case "RH" -> new MenuRh(api, usuario);
            case "GESTOR" -> new MenuGestor(api, usuario);
            case "COORDENADOR" -> new MenuCoordenador(api, usuario);
            default -> new MenuEstudante(api, usuario);
        };
        menu.abrir();
        api.setUsuarioId(null); // logout
    }

    // UC03, passo 5: o estudante cria o proprio acesso
    private static void cadastrarEstudante(ApiClient api) {
        Map<?, ?> novo = (Map<?, ?>) api.post("/usuarios", mapa(
                "nome", lerTexto("Nome"),
                "email", lerTexto("Email"),
                "senha", lerTexto("Senha"),
                "perfil", "ESTUDANTE",
                "instituicao", lerTexto("Instituição de ensino"),
                "curso", lerTexto("Curso")));
        System.out.println("  Cadastro feito! Seu id é " + novo.get("id") + ". Agora é só entrar.");
    }
}
