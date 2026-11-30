package br.com.infnet.estagio.exception;

// Vira 404 (igual a AlunoNotFoundException da etapa 1)
public class NaoEncontradoException extends RuntimeException {
    public NaoEncontradoException(String mensagem) {
        super(mensagem);
    }
}
