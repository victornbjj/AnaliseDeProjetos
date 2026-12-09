package br.com.barberpro.controller.api;

import java.util.NoSuchElementException;
import java.util.stream.Collectors;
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

/**
 * Converte as exceções dos services em respostas ProblemDetail (RFC 9457). Vale só para os
 * controllers da API: as telas Thymeleaf continuam tratando os próprios erros.
 */
@RestControllerAdvice(basePackageClasses = ApiExceptionHandler.class)
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

  @ExceptionHandler(IllegalArgumentException.class)
  ProblemDetail requisicaoInvalida(IllegalArgumentException ex) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
  }

  @ExceptionHandler(NoSuchElementException.class)
  ProblemDetail naoEncontrado(NoSuchElementException ex) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
  }

  /** Regras de negócio violadas: horário ocupado, prazo vencido, status que não permite a ação. */
  @ExceptionHandler(IllegalStateException.class)
  ProblemDetail conflito(IllegalStateException ex) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
  }

  /** Corrida barrada pelo banco, por exemplo o índice único do RF07 no Postgres. */
  @ExceptionHandler(DataIntegrityViolationException.class)
  ProblemDetail violacaoDeIntegridade(DataIntegrityViolationException ex) {
    return ProblemDetail.forStatusAndDetail(
        HttpStatus.CONFLICT,
        "A operação conflita com dados já gravados. Atualize e tente novamente.");
  }

  @Override
  protected ResponseEntity<Object> handleMethodArgumentNotValid(
      MethodArgumentNotValidException ex,
      HttpHeaders headers,
      HttpStatusCode status,
      WebRequest request) {
    String detalhe =
        ex.getBindingResult().getFieldErrors().stream()
            .map(erro -> erro.getField() + ": " + erro.getDefaultMessage())
            .sorted()
            .collect(Collectors.joining("; "));
    return handleExceptionInternal(
        ex, ProblemDetail.forStatusAndDetail(status, detalhe), headers, status, request);
  }

  @Override
  protected ResponseEntity<Object> handleMissingServletRequestParameter(
      MissingServletRequestParameterException ex,
      HttpHeaders headers,
      HttpStatusCode status,
      WebRequest request) {
    ProblemDetail problema =
        ProblemDetail.forStatusAndDetail(
            status, "Informe o parâmetro '" + ex.getParameterName() + "'.");
    return handleExceptionInternal(ex, problema, headers, status, request);
  }

  @Override
  protected ResponseEntity<Object> handleTypeMismatch(
      TypeMismatchException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
    ProblemDetail problema =
        ProblemDetail.forStatusAndDetail(
            status, "Valor inválido para '" + ex.getPropertyName() + "': " + ex.getValue());
    return handleExceptionInternal(ex, problema, headers, status, request);
  }

  @Override
  protected ResponseEntity<Object> handleHttpMessageNotReadable(
      HttpMessageNotReadableException ex,
      HttpHeaders headers,
      HttpStatusCode status,
      WebRequest request) {
    ProblemDetail problema =
        ProblemDetail.forStatusAndDetail(
            status,
            "Corpo da requisição inválido. Confira o JSON e o formato das datas"
                + " (ex.: 2026-12-10T14:30:00).");
    return handleExceptionInternal(ex, problema, headers, status, request);
  }
}
