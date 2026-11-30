package br.com.infnet.estagiocli;

import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.Map;

/**
 * Faz as requisicoes HTTP para a API (o "Bruno via codigo").
 * Usa o RestClient da aula 13. Depois do login, todas as requisicoes levam o header X-Usuario.
 *
 * As respostas sao lidas como Object: o Jackson transforma um JSON {..} em Map e um [..] em List.
 * Assim a CLI nao precisa repetir as classes do model da API.
 */
public class ApiClient {
    private final RestClient restClient;
    private Long usuarioId;

    public ApiClient(String baseUrl) {
        this.restClient = RestClient.create(baseUrl);
    }

    public void setUsuarioId(Long usuarioId) {
        this.usuarioId = usuarioId;
    }

    public Object get(String uri) {
        return restClient.get()
                .uri(uri)
                .header("X-Usuario", texto(usuarioId))
                .retrieve()
                .body(Object.class);
    }

    public Object post(String uri, Map<String, Object> corpo) {
        return restClient.post()
                .uri(uri)
                .header("X-Usuario", texto(usuarioId))
                .body(corpo)
                .retrieve()
                .body(Object.class);
    }

    public Object put(String uri, Map<String, Object> corpo) {
        return restClient.put()
                .uri(uri)
                .header("X-Usuario", texto(usuarioId))
                .body(corpo)
                .retrieve()
                .body(Object.class);
    }

    public void delete(String uri) {
        restClient.delete()
                .uri(uri)
                .header("X-Usuario", texto(usuarioId))
                .retrieve()
                .toBodilessEntity();
    }

    // Erro 4xx/5xx: a API devolve {"message": "..."}; aqui pegamos so o texto
    public static String mensagemDeErro(RestClientResponseException e) {
        try {
            Map<?, ?> corpo = e.getResponseBodyAs(Map.class);
            if (corpo != null && corpo.get("message") != null) {
                return corpo.get("message") + " (HTTP " + e.getStatusCode().value() + ")";
            }
        } catch (Exception ignorado) {
            // corpo vazio ou fora do formato: mostra so o status
        }
        return "HTTP " + e.getStatusCode().value();
    }

    private String texto(Long valor) {
        return valor == null ? "" : valor.toString();
    }
}
