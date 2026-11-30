package br.com.infnet.estagio.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.*;
import lombok.*;

// Todos os usuarios do sistema (UC14). O perfil diz o que cada um pode fazer.
@Getter
@Setter
@AllArgsConstructor @NoArgsConstructor
@ToString
public class Usuario {
    private Long id;

    @NotBlank(message = "Nome é obrigatório")
    private String nome;

    @NotBlank(message = "Email é obrigatório")
    @Pattern(
            regexp = "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$",
            message = "Deve ser um email valido!")
    private String email;

    // WRITE_ONLY: a senha chega no JSON de cadastro, mas nunca volta nas respostas
    @NotBlank(message = "Senha é obrigatória")
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @ToString.Exclude
    private String senha;

    @NotNull(message = "Perfil é obrigatório")
    private PerfilAcesso perfil;

    private String instituicao;   // estudante e coordenador
    private String curso;         // estudante
    private String area;          // gestor
}
