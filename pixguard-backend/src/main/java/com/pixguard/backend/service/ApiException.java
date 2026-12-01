package com.pixguard.backend.service;

import org.springframework.http.HttpStatus;
public class ApiException extends RuntimeException {
    private final HttpStatus status;
    private final String code;
    public ApiException(HttpStatus status, String code, String message) { super(message); this.status=status; this.code=code; }
    public HttpStatus getStatus() { return status; }
    public String getCode() { return code; }
    public static ApiException missing() { return new ApiException(HttpStatus.NOT_FOUND,"NOT_FOUND","Registro não encontrado."); }
    public static ApiException conflict(String message) { return new ApiException(HttpStatus.CONFLICT,"CONFLICT",message); }
    public static ApiException invalid(String message) { return new ApiException(HttpStatus.BAD_REQUEST,"VALIDATION_ERROR",message); }
    public static ApiException unauthenticated() { return new ApiException(HttpStatus.UNAUTHORIZED,"UNAUTHENTICATED","Entre na sua conta para continuar."); }
    public static ApiException forbidden() { return new ApiException(HttpStatus.FORBIDDEN,"FORBIDDEN","Você não tem permissão para esta operação."); }
}
