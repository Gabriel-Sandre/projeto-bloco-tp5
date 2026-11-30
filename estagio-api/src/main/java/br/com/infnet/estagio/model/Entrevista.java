package br.com.infnet.estagio.model;

import jakarta.validation.constraints.*;
import lombok.*;

import java.time.LocalDateTime;

// UC05 - Agendar entrevista
@Getter
@Setter
@AllArgsConstructor @NoArgsConstructor
@ToString
public class Entrevista {
    private Long id;

    @NotNull(message = "A candidatura é obrigatória")
    private Long candidaturaId;

    @NotNull(message = "Data e hora são obrigatórias")
    @Future(message = "A entrevista deve ser marcada para o futuro")
    private LocalDateTime dataHora;

    @NotNull(message = "Formato é obrigatório")
    private FormatoEntrevista formato;

    @NotBlank(message = "Local ou link é obrigatório")
    private String local;

    private Long entrevistadorId;
}
