package com.eventpro.advice;

import com.eventpro.dto.ErrorResponse;
import com.eventpro.exception.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.ValidationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    // ---------- Validation errors ----------

    @ExceptionHandler(ValidationException.class)
    public ResponseEntity<ErrorResponse> handleValidation(ValidationException ex, HttpServletRequest req) {

        return build(HttpStatus.BAD_REQUEST, "Données invalides", req, null);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleBeanValidation(MethodArgumentNotValidException ex, HttpServletRequest req) {

        Map<String, String> fieldErrors = new LinkedHashMap<>();

        ex.getBindingResult().getFieldErrors().forEach(error -> fieldErrors.putIfAbsent(error.getField(), error.getDefaultMessage()));

        return build(HttpStatus.BAD_REQUEST, "Données invalides", req, fieldErrors);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponse> handleConstraintViolation(ConstraintViolationException ex, HttpServletRequest req) {

        Map<String, String> fieldErrors = new LinkedHashMap<>();

        ex.getConstraintViolations().forEach(violation -> fieldErrors.putIfAbsent(violation.getPropertyPath().toString(), violation.getMessage()));

        return build(HttpStatus.BAD_REQUEST, "Données invalides", req, fieldErrors);
    }

    // ---------- Malformed requests ----------

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ErrorResponse> handleMalformed(Exception ex, HttpServletRequest req) {

        return build(HttpStatus.BAD_REQUEST, "Requête invalide ou mal formée", req, null);
    }

    // ---------- Resource errors ----------

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(ResourceNotFoundException ex, HttpServletRequest req) {

        return build(HttpStatus.NOT_FOUND, ex.getMessage(), req, null);
    }

    // ---------- Business conflicts ----------

    @ExceptionHandler({InsufficientStockException.class, TicketAlreadyUsedException.class, IdempotencyConflictException.class, ReservationExpiredException.class})
    public ResponseEntity<ErrorResponse> handleConflict(RuntimeException ex, HttpServletRequest req) {

        return build(HttpStatus.CONFLICT, ex.getMessage(), req, null);
    }

    // ---------- HTTP status errors ----------

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ErrorResponse> handleResponseStatus(ResponseStatusException ex, HttpServletRequest req) {

        HttpStatusCode code = ex.getStatusCode();

        return build(code, ex.getReason() != null ? ex.getReason() : "Une erreur est survenue", req, null);
    }

    // ---------- System errors ----------

    @ExceptionHandler(SystemException.class)
    public ResponseEntity<ErrorResponse> handleSystem(SystemException ex, HttpServletRequest req) {

        log.error("Erreur système sur {}", req.getRequestURI(), ex);

        return internalError(req);
    }

    // ---------- Authentication errors ----------

    @ExceptionHandler(InvalidTokenException.class)
    public ResponseEntity<ErrorResponse> handleInvalidToken(InvalidTokenException ex, HttpServletRequest req) {

        return build(HttpStatus.UNAUTHORIZED, "Token invalide ou expiré", req, null);
    }

    @ExceptionHandler(DisabledException.class)
    public ResponseEntity<ErrorResponse> handleDisabled(DisabledException ex, HttpServletRequest req) {

        return build(HttpStatus.UNAUTHORIZED, "Compte désactivé", req, null);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorResponse> handleAuthentication(AuthenticationException ex, HttpServletRequest req) {

        return build(HttpStatus.UNAUTHORIZED, "Email ou mot de passe incorrect", req, null);
    }

    // ---------- Authorization errors ----------

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(AccessDeniedException ex, HttpServletRequest req) {

        return build(HttpStatus.FORBIDDEN, "Accès refusé à cette ressource", req, null);
    }

    @ExceptionHandler(RoleNotAllowedException.class)
    public ResponseEntity<ErrorResponse> handleRoleNotAllowed(RoleNotAllowedException ex, HttpServletRequest req) {

        return build(HttpStatus.FORBIDDEN, ex.getMessage(), req, null);
    }

    // ---------- Unexpected errors ----------

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpected(Exception ex, HttpServletRequest req) {

        log.error("Erreur inattendue sur {}", req.getRequestURI(), ex);

        return internalError(req);
    }

    // ---------- Helper methods ----------

    private ResponseEntity<ErrorResponse> internalError(HttpServletRequest req) {

        return build(HttpStatus.INTERNAL_SERVER_ERROR, "Une erreur interne est survenue", req, null);
    }

    private ResponseEntity<ErrorResponse> build(HttpStatusCode code, String message, HttpServletRequest req, Map<String, String> fieldErrors) {

        HttpStatus status = HttpStatus.valueOf(code.value());

        ErrorResponse body = ErrorResponse.builder().timestamp(LocalDateTime.now()).status(status.value()).error(status.getReasonPhrase()).message(message).path(req.getRequestURI()).fieldErrors(fieldErrors).build();

        return ResponseEntity.status(status).body(body);
    }
}
