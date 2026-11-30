package br.com.infnet.estagio.model;

import lombok.*;

import java.time.LocalDate;

// UC10 - Avisos que aparecem no painel de cada usuario
@Getter
@Setter
@AllArgsConstructor @NoArgsConstructor
@ToString
public class Notificacao {
    private Long id;
    private Long usuarioId;
    private String mensagem;
    private LocalDate data;
}
