package br.com.infnet.estagio.model;

import lombok.*;

import java.time.LocalDate;

// UC09 - Avaliacao periodica (RN04)
@Getter
@Setter
@AllArgsConstructor @NoArgsConstructor
@ToString
public class Avaliacao {
    private Long id;
    private Long contratoId;
    private LocalDate dataPrevista;
    private LocalDate dataRealizacao;
    private Double nota;
    private String comentarios;
    private boolean atrasada;

    public boolean estaPendente() {
        return dataRealizacao == null;
    }

    // RN04: so bloqueia a avaliacao cuja data prevista ja chegou
    public boolean estaVencida(LocalDate hoje) {
        return estaPendente() && !hoje.isBefore(dataPrevista);
    }
}
