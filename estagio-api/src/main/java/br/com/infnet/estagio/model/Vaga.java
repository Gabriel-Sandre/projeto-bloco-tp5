package br.com.infnet.estagio.model;

import jakarta.validation.constraints.*;
import lombok.*;

import java.time.LocalDate;

// UC01 (gestor solicita) e UC02 (RH revisa e divulga)
@Getter
@Setter
@AllArgsConstructor @NoArgsConstructor
@ToString
public class Vaga {
    private Long id;

    @NotBlank(message = "Área é obrigatória")
    private String area;

    @NotBlank(message = "Atividades são obrigatórias")
    private String atividades;

    @NotNull(message = "Carga horária é obrigatória")
    @Min(value = 1, message = "A carga horária deve ser positiva")
    private Integer cargaHoraria;

    @NotNull(message = "Quantidade de vagas é obrigatória")
    @Min(value = 1, message = "A quantidade mínima é 1 vaga")
    private Integer quantidade;

    @NotBlank(message = "Requisitos de formação são obrigatórios")
    private String requisitos;

    private Long gestorId;
    private StatusVaga status;
    private LocalDate fimInscricoes;
    private String observacaoRh;
}
