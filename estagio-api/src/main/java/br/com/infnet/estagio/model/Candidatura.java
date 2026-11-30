package br.com.infnet.estagio.model;

import lombok.*;

import java.time.LocalDate;

// UC03, UC04, UC06 (vinculo com a IE) e UC19 (desistencia)
@Getter
@Setter
@AllArgsConstructor @NoArgsConstructor
@ToString
public class Candidatura {
    private Long id;
    private Long vagaId;
    private Long estudanteId;
    private LocalDate data;
    private StatusCandidatura status;
    private String observacao;
    private LocalDate dataDesistencia;
    private StatusVinculo statusVinculo;
    private String motivoVinculo;
}
