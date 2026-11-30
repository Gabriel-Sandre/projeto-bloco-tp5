package br.com.infnet.estagio.model;

import lombok.*;

import java.time.LocalDate;

// UC07 (contratacao) e UC11 (prorrogar, efetivar ou encerrar)
@Getter
@Setter
@AllArgsConstructor @NoArgsConstructor
@ToString
public class Contrato {
    private Long id;
    private Long candidaturaId;
    private Long estudanteId;
    private Long vagaId;
    private Long gestorId;
    private LocalDate dataInicio;
    private LocalDate dataTermino;
    private StatusContrato status;
    private String motivo;
    private Recomendacao recomendacao;

    // RN01: ativo ou prorrogado conta como contrato em vigor
    public boolean estaAtivo() {
        return status == StatusContrato.ATIVO || status == StatusContrato.PRORROGADO;
    }
}
