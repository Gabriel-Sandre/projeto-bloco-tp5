package br.com.infnet.estagio.model;

import jakarta.validation.constraints.*;
import lombok.*;

// UC20 - Parametros do programa (existe um so registro)
@Getter
@Setter
@AllArgsConstructor @NoArgsConstructor
@ToString
public class Parametros {
    @NotNull(message = "Duração máxima é obrigatória")
    @Min(value = 1, message = "A duração máxima deve ser positiva")
    private Integer duracaoMaximaMeses;

    @NotNull(message = "Periodicidade das avaliações é obrigatória")
    @Min(value = 1, message = "A periodicidade deve ser positiva")
    private Integer periodicidadeAvaliacaoDias;

    @NotNull(message = "Antecedência dos avisos é obrigatória")
    @Min(value = 1, message = "A antecedência deve ser positiva")
    private Integer antecedenciaAvisoDias;

    @NotNull(message = "Carga horária máxima é obrigatória")
    @Min(value = 1, message = "A carga horária máxima deve ser positiva")
    @Max(value = 40, message = "A Lei do Estágio limita a carga em 40h semanais")
    private Integer cargaHorariaMaxima;
}
