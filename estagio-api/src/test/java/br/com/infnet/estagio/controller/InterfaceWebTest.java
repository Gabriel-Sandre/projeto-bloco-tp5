package br.com.infnet.estagio.controller;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Extra do TP5: a interface web (pasta static) e entregue pela propria aplicacao
 * em http://localhost:8080, ao lado da API.
 */
@SpringBootTest
@AutoConfigureMockMvc
class InterfaceWebTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("A página inicial da interface web abre em /")
    void paginaInicial() throws Exception {
        mockMvc.perform(get("/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("id=\"tela-login\"")));
    }

    @Test
    @DisplayName("O JavaScript e o CSS da interface são servidos")
    void arquivosDaInterface() throws Exception {
        mockMvc.perform(get("/js/app.js"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("async function api(")));
        mockMvc.perform(get("/css/estilo.css"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("A API continua respondendo junto com a interface web")
    void apiContinuaFuncionando() throws Exception {
        mockMvc.perform(get("/vagas/abertas"))
                .andExpect(status().isOk());
    }
}
