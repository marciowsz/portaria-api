package dev.marciowsz.portaria.comum;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.core.PropertyReferenceException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Converte erros em respostas no formato Problem Details (RFC 9457). */
@RestControllerAdvice
class TratadorDeErros {

    @ExceptionHandler(NaoEncontradoException.class)
    ProblemDetail naoEncontrado(NaoEncontradoException e) {
        return problema(HttpStatus.NOT_FOUND, "Não encontrado", e.getMessage());
    }

    @ExceptionHandler(ConflitoException.class)
    ProblemDetail conflito(ConflitoException e) {
        return problema(HttpStatus.CONFLICT, "Conflito", e.getMessage());
    }

    @ExceptionHandler(RequisicaoInvalidaException.class)
    ProblemDetail regraDeEntrada(RequisicaoInvalidaException e) {
        return problema(HttpStatus.UNPROCESSABLE_CONTENT, "Dados inválidos", e.getMessage());
    }

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    ProblemDetail edicaoSimultanea(ObjectOptimisticLockingFailureException e) {
        return problema(HttpStatus.CONFLICT, "Conflito",
                "Outro operador alterou este registro ao mesmo tempo. Recarregue e tente de novo.");
    }

    @ExceptionHandler(PropertyReferenceException.class)
    ProblemDetail ordenacaoInvalida(PropertyReferenceException e) {
        return problema(HttpStatus.BAD_REQUEST, "Parâmetro inválido",
                "Não é possível ordenar por '" + e.getPropertyName() + "'.");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail dadoDuplicado(DataIntegrityViolationException e) {
        return problema(HttpStatus.CONFLICT, "Conflito", "O registro conflita com um dado que já existe.");
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail invalido(MethodArgumentNotValidException e) {
        Map<String, String> campos = new LinkedHashMap<>();
        e.getBindingResult().getFieldErrors()
                .forEach(f -> campos.putIfAbsent(f.getField(), f.getDefaultMessage()));
        ProblemDetail p = problema(HttpStatus.BAD_REQUEST, "Dados inválidos", "Um ou mais campos estão inválidos.");
        p.setProperty("campos", campos);
        return p;
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ProblemDetail ilegivel(HttpMessageNotReadableException e) {
        return problema(HttpStatus.BAD_REQUEST, "JSON inválido", "O corpo da requisição não pôde ser lido.");
    }

    private static ProblemDetail problema(HttpStatus status, String titulo, String detalhe) {
        ProblemDetail p = ProblemDetail.forStatusAndDetail(status, detalhe);
        p.setTitle(titulo);
        return p;
    }
}
