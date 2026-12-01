package com.pixguard.backend.controller;

import java.util.*;
import com.pixguard.backend.service.ApiException;
import jakarta.validation.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.HttpMediaTypeNotSupportedException;

@RestControllerAdvice
public class ApiExceptionHandler {
    public record ErrorBody(String code, String message, Map<String,String> fieldErrors) {}
    private ResponseEntity<ErrorBody> response(HttpStatus status, String code, String message) {
        return ResponseEntity.status(status).body(new ErrorBody(code,message,Map.of()));
    }
    @ExceptionHandler(ApiException.class)
    ResponseEntity<ErrorBody> domain(ApiException e) { return response(e.getStatus(),e.getCode(),e.getMessage()); }
    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ErrorBody> validation(MethodArgumentNotValidException e) {
        Map<String,String> fields = new TreeMap<>();
        e.getBindingResult().getFieldErrors().forEach(f -> fields.putIfAbsent(f.getField(),f.getDefaultMessage()));
        return ResponseEntity.badRequest().body(new ErrorBody("VALIDATION_ERROR","Dados inválidos.",fields));
    }
    @ExceptionHandler({HttpMessageNotReadableException.class,MethodArgumentTypeMismatchException.class,
        MissingServletRequestParameterException.class,ConstraintViolationException.class})
    ResponseEntity<ErrorBody> invalid(Exception e) { return response(HttpStatus.BAD_REQUEST,"INVALID_REQUEST","Verifique os campos, tipos e parâmetros enviados."); }
    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<ErrorBody> integrity(Exception e) { return response(HttpStatus.CONFLICT,"DATA_CONFLICT","Registro duplicado ou vinculado a outros dados. Verifique os dados ou desative o registro."); }
    @ExceptionHandler(ConcurrencyFailureException.class)
    ResponseEntity<ErrorBody> concurrency(Exception e) { return response(HttpStatus.CONFLICT,"CONCURRENT_CHANGE","O registro foi alterado. Recarregue e tente novamente."); }
    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<ErrorBody> forbidden(Exception e) { return response(HttpStatus.FORBIDDEN,"FORBIDDEN","Você não tem permissão para esta operação."); }
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    ResponseEntity<ErrorBody> method(Exception e) { return response(HttpStatus.METHOD_NOT_ALLOWED,"METHOD_NOT_ALLOWED","Método não permitido."); }
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    ResponseEntity<ErrorBody> media(Exception e) { return response(HttpStatus.UNSUPPORTED_MEDIA_TYPE,"UNSUPPORTED_MEDIA_TYPE","Envie o tipo de conteúdo esperado pelo endpoint."); }
    @ExceptionHandler(Exception.class)
    ResponseEntity<ErrorBody> unexpected(Exception e) { return response(HttpStatus.INTERNAL_SERVER_ERROR,"INTERNAL_ERROR","Não foi possível concluir a operação."); }
    @ExceptionHandler(org.springframework.web.servlet.resource.NoResourceFoundException.class)
    ResponseEntity<ErrorBody> missing(Exception e) { return response(HttpStatus.NOT_FOUND,"NOT_FOUND","Endpoint não encontrado."); }
}
