package br.com.agendamento.comum;

import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import org.springframework.beans.TypeMismatchException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** Transforma os erros em respostas padronizadas (RFC 9457), com as mensagens da agenda em português. */
@RestControllerAdvice
public class TratadorDeErros extends ResponseEntityExceptionHandler {

    /** Nome da restrição no schema.sql e a mensagem que a pessoa recebe. */
    private static final Map<String, String> MENSAGENS = Map.of(
            "UK_PACIENTE_EMAIL", "Já existe um paciente com este e-mail.",
            "UK_HORARIO_PROFISSIONAL", "Este profissional já tem um horário aberto neste início.",
            "UK_CONSULTA_HORARIO", "Este horário já está ocupado por outra consulta.",
            "UK_CONSULTA_PACIENTE", "Este paciente já tem uma consulta marcada neste mesmo horário.");

    @ExceptionHandler
    ProblemDetail naoEncontrado(NaoEncontradoException e) {
        return problema(HttpStatus.NOT_FOUND, "Não encontrado", e.getMessage());
    }

    @ExceptionHandler
    ProblemDetail regraViolada(RegraVioladaException e) {
        return problema(HttpStatus.CONFLICT, "Pedido não permitido", e.getMessage());
    }

    @ExceptionHandler
    ProblemDetail valorRepetido(DataIntegrityViolationException e) {
        String causa = String.valueOf(e.getMostSpecificCause().getMessage()).toUpperCase(Locale.ROOT);
        return MENSAGENS.entrySet().stream()
                .filter(item -> causa.contains(item.getKey()))
                .findFirst()
                .map(item -> problema(HttpStatus.CONFLICT, "Pedido não permitido", item.getValue()))
                .orElseThrow(() -> e);
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException e, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        Map<String, String> campos = new TreeMap<>();
        e.getBindingResult().getFieldErrors()
                .forEach(erro -> campos.putIfAbsent(erro.getField(), erro.getDefaultMessage()));
        ProblemDetail corpo = problema(HttpStatus.BAD_REQUEST, "Dados inválidos", "Confira os campos informados.");
        corpo.setProperty("campos", campos);
        return ResponseEntity.badRequest().body(corpo);
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException e, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return ResponseEntity.badRequest().body(problema(HttpStatus.BAD_REQUEST, "Dados inválidos",
                "O corpo do pedido não é um JSON válido ou tem um valor no formato errado."));
    }

    @Override
    protected ResponseEntity<Object> handleTypeMismatch(
            TypeMismatchException e, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return ResponseEntity.badRequest().body(problema(HttpStatus.BAD_REQUEST, "Dados inválidos",
                "O valor \"" + e.getValue() + "\" não está no formato esperado."));
    }

    @Override
    protected ResponseEntity<Object> handleMissingServletRequestParameter(
            MissingServletRequestParameterException e, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return ResponseEntity.badRequest().body(problema(HttpStatus.BAD_REQUEST, "Dados inválidos",
                "Informe \"" + e.getParameterName() + "\" no endereço."));
    }

    private static ProblemDetail problema(HttpStatus status, String titulo, String detalhe) {
        ProblemDetail corpo = ProblemDetail.forStatusAndDetail(status, detalhe);
        corpo.setTitle(titulo);
        return corpo;
    }
}
