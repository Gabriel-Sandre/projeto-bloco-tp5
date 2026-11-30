package br.com.infnet.estagio.controller;

import br.com.infnet.estagio.exception.AcessoNegadoException;
import br.com.infnet.estagio.exception.NaoEncontradoException;
import br.com.infnet.estagio.model.ErrorResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * Tratamento GLOBAL de erros: em vez de repetir o @ExceptionHandler em cada controller,
 * ele fica aqui uma vez so e vale para todos. Todo erro volta como ErrorResponse.
 *
 * Os services lancam:
 *  - IllegalArgumentException / IllegalStateException -> regra de negocio nao atendida (400)
 *  - NaoEncontradoException -> 404
 *  - AcessoNegadoException  -> 403
 */
@RestControllerAdvice
public class TratamentoDeErros {

    @ExceptionHandler({IllegalArgumentException.class, IllegalStateException.class})
    public ResponseEntity<ErrorResponse> regraDeNegocio(RuntimeException e) {
        return ResponseEntity.badRequest().body(new ErrorResponse(e.getMessage()));
    }

    @ExceptionHandler(NaoEncontradoException.class)
    public ResponseEntity<ErrorResponse> naoEncontrado(NaoEncontradoException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ErrorResponse(e.getMessage()));
    }

    @ExceptionHandler(AcessoNegadoException.class)
    public ResponseEntity<ErrorResponse> acessoNegado(AcessoNegadoException e) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(new ErrorResponse(e.getMessage()));
    }

    // @Valid encontrou um campo invalido: devolve a mensagem da primeira regra que falhou
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> validacao(MethodArgumentNotValidException e) {
        String mensagem = e.getBindingResult().getAllErrors().get(0).getDefaultMessage();
        return ResponseEntity.badRequest().body(new ErrorResponse(mensagem));
    }

    // Sem o header X-Usuario: ninguem fez login
    @ExceptionHandler(MissingRequestHeaderException.class)
    public ResponseEntity<ErrorResponse> semLogin() {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(new ErrorResponse("Faça login: envie o header X-Usuario com o seu id"));
    }

    // JSON mal formado, data em formato errado ou valor fora do enum
    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ErrorResponse> valorInvalido() {
        return ResponseEntity.badRequest().body(new ErrorResponse(
                "Requisição inválida. Confira os valores enviados (datas no formato AAAA-MM-DD)"));
    }
}
