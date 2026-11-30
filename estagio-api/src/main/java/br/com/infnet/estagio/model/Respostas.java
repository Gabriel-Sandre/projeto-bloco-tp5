package br.com.infnet.estagio.model;

import java.time.LocalDate;
import java.util.List;

/**
 * DTOs de SAIDA: o que a API devolve quando a resposta junta dados de varias classes.
 */
public class Respostas {

    // Resposta simples so com um texto (ex.: resultado da verificacao de prazos)
    public record Mensagem(String mensagem) {
    }

    // UC12 - "Meu estagio": contrato, plano e avaliacoes (ou as candidaturas, se nao tiver contrato)
    public record SituacaoEstagio(
            Contrato contrato,
            List<AtividadePlano> plano,
            List<Avaliacao> avaliacoes,
            List<Candidatura> candidaturas) {
    }

    // UC13 - Visao consolidada do programa
    public record RelatorioConsolidado(
            int vagasAbertas,
            int candidaturasEmAndamento,
            int estagiariosAtivos,
            int avaliacoesVencidas,
            int contratosAVencer) {
    }

    // UC13 - Uma linha do relatorio da instituicao de ensino
    public record RelatorioEstagiario(
            String estudante,
            Long contratoId,
            StatusContrato status,
            LocalDate dataInicio,
            LocalDate dataTermino,
            int atividadesNoPlano,
            int avaliacoesConcluidas,
            int avaliacoesPendentes,
            Double mediaNotas) {
    }
}
