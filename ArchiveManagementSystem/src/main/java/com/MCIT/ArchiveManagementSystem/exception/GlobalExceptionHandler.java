package com.MCIT.ArchiveManagementSystem.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.server.ResponseStatusException;

import jakarta.servlet.http.HttpServletRequest;

import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, Object>> handleResponseStatusException(ResponseStatusException ex) {
        Map<String, Object> body = new HashMap<>();
        body.put("status", ex.getStatusCode().value());
        body.put("error", ex.getStatusCode().toString());
        body.put("message", ex.getReason());
        
        return new ResponseEntity<>(body, ex.getStatusCode());
    }

    // The database refused the change. The message is a code that the frontend translates.
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> handleDataIntegrityViolation(
            DataIntegrityViolationException ex, HttpServletRequest request) {
        logger.warn("{} {} refused by the database: {}", request.getMethod(), request.getRequestURI(),
                ex.getMostSpecificCause().getMessage());

        String sqlState = ex.getMostSpecificCause() instanceof SQLException sql ? sql.getSQLState() : null;
        HttpStatus status = HttpStatus.BAD_REQUEST;
        String code = "INVALID_DATA";
        if ("23503".equals(sqlState) && "DELETE".equals(request.getMethod())) { // foreign key
            status = HttpStatus.CONFLICT;
            code = "RECORD_IN_USE";
        } else if ("23505".equals(sqlState)) { // unique
            status = HttpStatus.CONFLICT;
            code = "DUPLICATE_RECORD";
        } else if ("22001".equals(sqlState)) { // longer than the column
            code = "TEXT_TOO_LONG";
        }

        Map<String, Object> body = new HashMap<>();
        body.put("status", status.value());
        body.put("error", status.toString());
        body.put("message", code);
        return new ResponseEntity<>(body, status);
    }
}
