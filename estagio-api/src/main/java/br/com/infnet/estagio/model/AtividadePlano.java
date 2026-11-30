package br.com.infnet.estagio.model;

import jakarta.validation.constraints.*;
import lombok.*;

import java.time.LocalDate;

// UC08 - Cada vez que o gestor salva o plano, as atividades ganham uma nova versao
@Getter
@Setter
@AllArgsConstructor @NoArgsConstructor
@ToString
public class AtividadePlano {
    private Long id;
    private Long contratoId;
    private Integer versao;

    @NotBlank(message = "A descrição da atividade é obrigatória")
    private String descricao;

    private String objetivo;

    @NotNull(message = "O início da atividade é obrigatório")
    private LocalDate inicio;

    @NotNull(message = "O fim da atividade é obrigatório")
    private LocalDate fim;
}
