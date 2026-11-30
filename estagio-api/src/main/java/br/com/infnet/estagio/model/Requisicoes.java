package br.com.infnet.estagio.model;

import jakarta.validation.constraints.*;

import java.time.LocalDate;
import java.util.List;

/**
 * DTOs de ENTRADA (aula 14): records so para carregar os dados que chegam no corpo das requisicoes.
 * Ficam juntos neste arquivo porque sao pequenos.
 */
public class Requisicoes {

    public record LoginRequest(
            @NotBlank(message = "Email é obrigatório") String email,
            @NotBlank(message = "Senha é obrigatória") String senha) {
    }

    public record DivulgarRequest(
            @NotNull(message = "O fim das inscrições é obrigatório")
            @FutureOrPresent(message = "O fim das inscrições não pode estar no passado")
            LocalDate fimInscricoes) {
    }

    public record MotivoRequest(
            @NotBlank(message = "O motivo é obrigatório") String motivo) {
    }

    public record CandidaturaRequest(
            @NotNull(message = "A vaga é obrigatória") Long vagaId) {
    }

    public record ResultadoEtapaRequest(
            @NotNull(message = "Informe se foi aprovado") Boolean aprovado,
            String observacao) {
    }

    public record RespostaVinculoRequest(
            @NotNull(message = "Informe se o vínculo foi confirmado") Boolean confirmado,
            String motivo) {
    }

    public record ContratacaoRequest(
            @NotNull(message = "A candidatura é obrigatória") Long candidaturaId,
            @NotNull(message = "A data de início é obrigatória") LocalDate dataInicio,
            @NotNull(message = "A data de término é obrigatória") LocalDate dataTermino) {
    }

    public record RecomendacaoRequest(
            @NotNull(message = "A recomendação é obrigatória") Recomendacao recomendacao) {
    }

    public record ProrrogacaoRequest(
            @NotNull(message = "A nova data de término é obrigatória") LocalDate novaDataTermino,
            @NotBlank(message = "O motivo é obrigatório") String motivo) {
    }

    public record EncerramentoRequest(
            @NotNull(message = "A data de encerramento é obrigatória") LocalDate data,
            String motivo) {
    }

    public record AvaliacaoRequest(
            @NotNull(message = "A nota é obrigatória")
            @DecimalMin(value = "0", message = "A nota mínima é 0")
            @DecimalMax(value = "10", message = "A nota máxima é 10")
            Double nota,
            String comentarios) {
    }

    public record PlanoRequest(
            @NotEmpty(message = "Informe ao menos uma atividade") List<AtividadePlano> atividades) {
    }
}
