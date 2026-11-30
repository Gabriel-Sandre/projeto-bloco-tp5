package br.com.infnet.estagio.exception;

// Vira 403: o usuario esta logado, mas o perfil dele nao pode fazer isso (UC14)
public class AcessoNegadoException extends RuntimeException {
    public AcessoNegadoException(String mensagem) {
        super(mensagem);
    }
}
