package br.com.infnet.estagio.service;

import br.com.infnet.estagio.exception.AcessoNegadoException;
import br.com.infnet.estagio.model.StatusVaga;
import br.com.infnet.estagio.model.Vaga;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

// UC01 e UC02. Usuarios de exemplo: 1 = RH (Marina), 2 = gestor (Carlos), 6 = estudante (Ana)
@SpringBootTest
public class VagaServiceTest {
    private static final Long RH = 1L;
    private static final Long GESTOR = 2L;
    private static final Long ESTUDANTE = 6L;

    @Autowired
    private VagaService service;

    @Test
    @DisplayName("UC01: a vaga solicitada pelo gestor fica aguardando a revisão do RH")
    public void deveSolicitarVaga() {
        //Arrange
        Vaga vaga = novaVaga(30);
        //Act
        Vaga resultado = service.solicitar(GESTOR, vaga);
        //Assert
        assertNotNull(resultado.getId());
        assertEquals(StatusVaga.AGUARDANDO_REVISAO, resultado.getStatus());
        assertEquals(GESTOR, resultado.getGestorId());
    }

    @ParameterizedTest
    @CsvSource({"31", "35", "40"})
    @DisplayName("UC01 fluxo 4a: carga horária acima do máximo do programa (30h) é recusada")
    public void naoDeveAceitarCargaAcimaDoMaximo(int cargaHoraria) {
        Vaga vaga = novaVaga(cargaHoraria);

        IllegalArgumentException erro = assertThrows(IllegalArgumentException.class,
                () -> service.solicitar(GESTOR, vaga));

        assertTrue(erro.getMessage().contains("carga horária"));
    }

    @Test
    @DisplayName("UC14: estudante não pode solicitar vaga")
    public void estudanteNaoPodeSolicitarVaga() {
        assertThrows(AcessoNegadoException.class, () -> service.solicitar(ESTUDANTE, novaVaga(20)));
    }

    @Test
    @DisplayName("UC02: depois de divulgada, a vaga não pode ser divulgada de novo")
    public void naoDeveDivulgarDuasVezes() {
        //Arrange
        Vaga vaga = service.solicitar(GESTOR, novaVaga(20));
        service.divulgar(RH, vaga.getId(), LocalDate.now().plusDays(10));
        //Act + Assert
        assertEquals(StatusVaga.DIVULGADA, vaga.getStatus());
        assertThrows(IllegalStateException.class,
                () -> service.divulgar(RH, vaga.getId(), LocalDate.now().plusDays(10)));
    }

    private Vaga novaVaga(int cargaHoraria) {
        return new Vaga(null, "Tecnologia", "Apoio ao time de dados", cargaHoraria, 1,
                "Sistemas de Informacao", null, null, null, null);
    }
}
