package br.com.infnet.estagiocli;

import java.util.Map;

import static br.com.infnet.estagiocli.Console.*;

// Coordenador da instituicao de ensino: UC06
public class MenuCoordenador extends Menu {

    public MenuCoordenador(ApiClient api, Map<?, ?> usuario) {
        super(api, usuario);
    }

    @Override
    protected String titulo() {
        return "Menu do Coordenador";
    }

    @Override
    protected String[] opcoes() {
        return new String[]{
                "Pedidos de confirmação de vínculo",  // 1
                "Confirmar vínculo",                  // 2
                "Recusar vínculo",                    // 3
                "Minhas notificações"                 // 4
        };
    }

    @Override
    protected void executar(int opcao) {
        switch (opcao) {
            case 1 -> imprimir(api.get("/candidaturas/vinculos-pendentes"));
            case 2 -> {
                Long id = lerNumero("Id da candidatura");
                imprimir(api.post("/candidaturas/" + id + "/vinculo/resposta", mapa("confirmado", true, "motivo", null)));
            }
            case 3 -> {
                Long id = lerNumero("Id da candidatura");
                String motivo = lerTexto("Motivo da recusa");
                imprimir(api.post("/candidaturas/" + id + "/vinculo/resposta", mapa("confirmado", false, "motivo", motivo)));
            }
            case 4 -> verNotificacoes();
        }
    }
}
