package br.com.meucaixa.handler;

import br.com.meucaixa.controller.response.ErroResponse;
import br.com.meucaixa.exception.ConflitoException;
import br.com.meucaixa.exception.RecursoNaoEncontradoException;
import br.com.meucaixa.exception.RegraNegocioException;
import jakarta.validation.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.stream.Collectors;

/**
 * Converte as exceções da aplicação em respostas HTTP com um formato único:
 *   { "mensagem": "Saldo insuficiente. Disponível: R$ 120.00" }
 */
@RestControllerAdvice
public class ErroHandler {

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ErroResponse tratarNaoEncontrado(RecursoNaoEncontradoException e) {
        return new ErroResponse(e.getMessage());
    }

    @ExceptionHandler(RegraNegocioException.class)
    @ResponseStatus(HttpStatus.UNPROCESSABLE_CONTENT)
    public ErroResponse tratarRegraNegocio(RegraNegocioException e) {
        return new ErroResponse(e.getMessage());
    }

    @ExceptionHandler(ConflitoException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErroResponse tratarConflito(ConflitoException e) {
        return new ErroResponse(e.getMessage());
    }

    /** Falhas do @Valid no corpo: junta as mensagens de todos os campos inválidos. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErroResponse tratarCamposInvalidos(MethodArgumentNotValidException e) {
        String mensagem = e.getBindingResult().getFieldErrors().stream()
                .map(erro -> erro.getDefaultMessage())
                .sorted()
                .collect(Collectors.joining("; "));
        return new ErroResponse(mensagem);
    }

    /** Falhas de validação em parâmetros de URL (ex.: @Positive no valor da simulação). */
    @ExceptionHandler(HandlerMethodValidationException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErroResponse tratarParametrosInvalidos(HandlerMethodValidationException e) {
        String mensagem = e.getAllErrors().stream()
                .map(erro -> erro.getDefaultMessage())
                .sorted()
                .collect(Collectors.joining("; "));
        return new ErroResponse(mensagem);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErroResponse tratarRestricao(ConstraintViolationException e) {
        return new ErroResponse(e.getConstraintViolations().stream()
                .map(violacao -> violacao.getMessage())
                .sorted()
                .collect(Collectors.joining("; ")));
    }

    /** JSON com sintaxe quebrada ou valor de enum que não existe (ex.: "tipo": "SALARIO"). */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErroResponse tratarCorpoInvalido() {
        return new ErroResponse("Corpo da requisição inválido. Confira o JSON e os valores enviados");
    }

    /** Parâmetro de URL com tipo errado, ex.: /contas/abc ou ?mes=dezembro. */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErroResponse tratarParametroInvalido(MethodArgumentTypeMismatchException e) {
        return new ErroResponse("Valor inválido para o parâmetro '" + e.getName() + "': " + e.getValue());
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErroResponse tratarParametroFaltando(MissingServletRequestParameterException e) {
        return new ErroResponse("O parâmetro '" + e.getParameterName() + "' é obrigatório");
    }

    /** Duas operações alteraram a mesma conta ao mesmo tempo (ver @Version e a trava em ContaRepository). */
    @ExceptionHandler({OptimisticLockingFailureException.class, PessimisticLockingFailureException.class})
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErroResponse tratarConcorrencia() {
        return new ErroResponse("A conta foi alterada por outra operação. Tente novamente");
    }

    /** Última barreira: uma restrição do banco (UNIQUE, CHECK, FOREIGN KEY...) foi violada. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErroResponse tratarIntegridade() {
        return new ErroResponse("A operação viola uma restrição do banco de dados");
    }
}
