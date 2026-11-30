package br.com.infnet.estagio.service;

import br.com.infnet.estagio.model.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Testes das regras de negocio do TP1/TP4 (RN01 a RN04, MR4 e MR5).
 * Cada teste cria os proprios dados, para nao depender da ordem em que os testes rodam.
 */
@SpringBootTest
public class RegrasDeNegocioTest {
    private static final Long RH = 1L;
    private static final Long GESTOR = 2L;

    @Autowired
    private UsuarioService usuarioService;
    @Autowired
    private VagaService vagaService;
    @Autowired
    private CandidaturaService candidaturaService;
    @Autowired
    private ContratoService contratoService;
    @Autowired
    private ContratacaoService contratacaoService;
    @Autowired
    private AvaliacaoService avaliacaoService;

    @Test
    @DisplayName("MR4 / RN01: quem tem contrato ativo não pode se candidatar")
    public void deveBloquearCandidaturaDeQuemTemContrato() {
        //Arrange
        Usuario estudante = novoEstudante();
        Vaga vaga = vagaAberta();
        contratoService.adicionar(new Contrato(null, null, estudante.getId(), vaga.getId(), GESTOR,
                LocalDate.now(), LocalDate.now().plusMonths(6), StatusContrato.ATIVO, null, null));
        //Act
        IllegalStateException erro = assertThrows(IllegalStateException.class,
                () -> candidaturaService.candidatar(estudante.getId(), vaga.getId()));
        //Assert
        assertTrue(erro.getMessage().startsWith("RN01"));
    }

    @Test
    @DisplayName("UC03 fluxo 7a: não pode se candidatar duas vezes na mesma vaga")
    public void naoDevePermitirCandidaturaRepetida() {
        Usuario estudante = novoEstudante();
        Vaga vaga = vagaAberta();
        candidaturaService.candidatar(estudante.getId(), vaga.getId());

        assertThrows(IllegalArgumentException.class,
                () -> candidaturaService.candidatar(estudante.getId(), vaga.getId()));
    }

    @Test
    @DisplayName("UC19: desiste uma vez; depois de decidida, não desiste mais (fluxo 3a)")
    public void deveDesistirSoUmaVez() {
        Usuario estudante = novoEstudante();
        Candidatura candidatura = candidaturaService.candidatar(estudante.getId(), vagaAberta().getId());

        Candidatura resultado = candidaturaService.desistir(estudante.getId(), candidatura.getId());

        assertEquals(StatusCandidatura.DESISTENTE, resultado.getStatus());
        assertEquals(LocalDate.now(), resultado.getDataDesistencia());
        assertThrows(IllegalStateException.class,
                () -> candidaturaService.desistir(estudante.getId(), candidatura.getId()));
    }

    @Test
    @DisplayName("RN03: sem o vínculo confirmado pela instituição não há contratação")
    public void naoDeveContratarSemVinculoConfirmado() {
        //Arrange: candidato selecionado, mas o coordenador ainda nao confirmou
        Usuario estudante = novoEstudante();
        Candidatura candidatura = candidaturaService.candidatar(estudante.getId(), vagaAberta().getId());
        candidaturaService.selecionar(GESTOR, candidatura.getId());
        //Act
        IllegalStateException erro = assertThrows(IllegalStateException.class,
                () -> contratacaoService.registrar(RH, candidatura.getId(), LocalDate.now(), LocalDate.now().plusMonths(6)));
        //Assert
        assertTrue(erro.getMessage().startsWith("RN03"));
    }

    @Test
    @DisplayName("RN04 / MR5: avaliação vencida e não feita bloqueia a efetivação")
    public void deveBloquearEfetivacaoComAvaliacaoVencida() {
        // contrato que comecou ha 100 dias: a avaliacao do dia 90 ja venceu
        Contrato contrato = novoContrato(LocalDate.now().minusDays(100), LocalDate.now().plusDays(80));

        IllegalStateException erro = assertThrows(IllegalStateException.class,
                () -> contratoService.efetivar(RH, contrato.getId(), "Efetivação"));

        assertTrue(erro.getMessage().startsWith("RN04"));
    }

    @Test
    @DisplayName("RN04: depois que o gestor conclui a avaliação, a prorrogação é liberada")
    public void deveProrrogarDepoisDaAvaliacao() {
        //Arrange
        Contrato contrato = novoContrato(LocalDate.now().minusDays(100), LocalDate.now().plusDays(80));
        for (Avaliacao avaliacao : avaliacaoService.listarVencidas(contrato.getId())) {
            avaliacaoService.concluir(avaliacao, 9.0, "Muito bom");
        }
        LocalDate novaData = LocalDate.now().plusDays(200);
        //Act
        Contrato resultado = contratoService.prorrogar(RH, contrato.getId(), novaData, "Bom desempenho");
        //Assert
        assertEquals(StatusContrato.PRORROGADO, resultado.getStatus());
        assertEquals(novaData, resultado.getDataTermino());
        assertEquals(3, avaliacaoService.listarDoContrato(contrato.getId()).size()); // o calendario cresceu
    }

    @Test
    @DisplayName("RN02: a prorrogação não pode passar da duração máxima (24 meses)")
    public void naoDeveProrrogarAlemDoLimite() {
        Contrato contrato = novoContrato(LocalDate.now(), LocalDate.now().plusMonths(6));

        IllegalStateException erro = assertThrows(IllegalStateException.class,
                () -> contratoService.prorrogar(RH, contrato.getId(), LocalDate.now().plusMonths(30), "x"));

        assertTrue(erro.getMessage().startsWith("RN02"));
    }

    @Test
    @DisplayName("UC11 fluxo A1: desligamento antecipado exige motivo")
    public void desligamentoAntecipadoExigeMotivo() {
        Contrato contrato = novoContrato(LocalDate.now(), LocalDate.now().plusMonths(6));

        assertThrows(IllegalArgumentException.class,
                () -> contratoService.encerrar(RH, contrato.getId(), LocalDate.now().plusMonths(1), ""));
    }

    // ---- dados de apoio ----

    private Usuario novoEstudante() {
        String email = "teste" + System.nanoTime() + "@email.com";
        return usuarioService.cadastrar(null, new Usuario(null, "Estudante Teste", email, "123",
                PerfilAcesso.ESTUDANTE, "Universidade Federal Exemplo", "Sistemas de Informacao", null));
    }

    private Vaga vagaAberta() {
        Vaga vaga = vagaService.solicitar(GESTOR, new Vaga(null, "Tecnologia", "Apoio", 20, 5,
                "Sistemas de Informacao", null, null, null, null));
        return vagaService.divulgar(RH, vaga.getId(), LocalDate.now().plusDays(10));
    }

    private Contrato novoContrato(LocalDate inicio, LocalDate termino) {
        Contrato contrato = contratoService.adicionar(new Contrato(null, null, novoEstudante().getId(), 1L, GESTOR,
                inicio, termino, StatusContrato.ATIVO, null, null));
        avaliacaoService.gerarCalendario(contrato, 90);
        return contrato;
    }
}
