
package com.gestionhoteles.backend.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.MethodArgumentNotValidException;

import java.util.*;

@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log =
            LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(ResourceNotFoundException.class)
    ResponseEntity<Map<String,Object>> missing(ResourceNotFoundException e) {
        return response(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler({
        BadRequestException.class,
        org.springframework.dao.DataIntegrityViolationException.class
    })
    ResponseEntity<Map<String,Object>> bad(Exception e) {
        return response(HttpStatus.BAD_REQUEST,
                e instanceof BadRequestException
                ? e.getMessage()
                : "Los datos no cumplen las restricciones de la base de datos.");
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<Map<String,Object>> invalid(MethodArgumentNotValidException e) {
        String m = e.getBindingResult().getFieldErrors().stream()
                .map(x -> x.getField() + ": " + x.getDefaultMessage())
                .findFirst().orElse("Solicitud inválida");
        return response(HttpStatus.BAD_REQUEST, m);
    }

    /** Respeta el codigo de ResponseStatusException (ej. 401 cuando no hay sesion de admin). */
    @ExceptionHandler(org.springframework.web.server.ResponseStatusException.class)
    ResponseEntity<Map<String,Object>> status(
            org.springframework.web.server.ResponseStatusException e) {
        HttpStatus s = HttpStatus.valueOf(e.getStatusCode().value());
        return response(s, e.getReason() != null ? e.getReason() : s.getReasonPhrase());
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<Map<String,Object>> unexpected(Exception e) {
        log.error("ERROR INTERNO EN LA APLICACIÓN:", e);
        return response(HttpStatus.INTERNAL_SERVER_ERROR,
                "Ocurrió un error interno.");
    }

    private ResponseEntity<Map<String,Object>> response(
            HttpStatus s, String m) {
        return ResponseEntity.status(s)
                .body(Map.of("codigo", s.value(), "mensaje", m));
    }
}
