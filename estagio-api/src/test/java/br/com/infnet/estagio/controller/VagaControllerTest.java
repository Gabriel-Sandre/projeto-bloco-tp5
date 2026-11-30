package br.com.infnet.estagio.controller;

import br.com.infnet.estagio.model.StatusVaga;
import br.com.infnet.estagio.model.Vaga;
import br.com.infnet.estagio.service.VagaService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Teste de CONTROLLER com MockMvc (aula 14): sobe so a parte web e o service vira mock.
 * O que se testa aqui e a entrada e a saida HTTP (status e JSON), nao a regra de negocio.
 */
@WebMvcTest(VagaController.class)
class VagaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private VagaService vagaService;

    @Test
    @DisplayName("GET /vagas/0 deve responder 400 (id inválido)")
    void idInvalido() throws Exception {
        mockMvc.perform(get("/vagas/0"))
                .andDo(print())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Id inválido"));
    }

    @Test
    @DisplayName("GET /vagas/99 deve responder 404 quando a vaga não existe")
    void vagaNaoEncontrada() throws Exception {
        when(vagaService.buscarPeloId(99L)).thenReturn(null);

        mockMvc.perform(get("/vagas/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("POST /vagas sem área deve responder 400 com a mensagem da validação")
    void vagaSemArea() throws Exception {
        String json = """
                {
                  "atividades": "Apoio",
                  "cargaHoraria": 20,
                  "quantidade": 1,
                  "requisitos": "Sistemas"
                }
                """;

        mockMvc.perform(post("/vagas")
                        .header("X-Usuario", 2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Área é obrigatória"));

        verify(vagaService, never()).solicitar(any(), any());   // nem chegou no service
    }

    @Test
    @DisplayName("POST /vagas válido deve responder 201 com a vaga criada")
    void deveCriarVaga() throws Exception {
        Vaga criada = new Vaga(3L, "Tecnologia", "Apoio", 20, 1, "Sistemas", 2L,
                StatusVaga.AGUARDANDO_REVISAO, null, null);
        when(vagaService.solicitar(eq(2L), any())).thenReturn(criada);
        String json = """
                {
                  "area": "Tecnologia",
                  "atividades": "Apoio",
                  "cargaHoraria": 20,
                  "quantidade": 1,
                  "requisitos": "Sistemas"
                }
                """;

        mockMvc.perform(post("/vagas")
                        .header("X-Usuario", 2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(3))
                .andExpect(jsonPath("$.status").value("AGUARDANDO_REVISAO"));
    }

    @Test
    @DisplayName("POST /vagas sem o header X-Usuario deve responder 401")
    void semLogin() throws Exception {
        mockMvc.perform(post("/vagas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized());
    }
}
