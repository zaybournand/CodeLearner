package com.learn2code.backend.common.exception;
import java.util.Map;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.AccessDeniedException;
@RestControllerAdvice
public class GlobalExceptionHandler {
 @ExceptionHandler(com.learn2code.backend.reliability.RequestConflictException.class)
 public ResponseEntity<?> reused(Exception ex) { return ResponseEntity.status(409).body(Map.of("message",ex.getMessage())); }
 @ExceptionHandler(org.springframework.web.bind.MissingRequestHeaderException.class)
 public ResponseEntity<?> missingHeader(Exception ex) { return ResponseEntity.badRequest().body(Map.of("message","An Idempotency-Key UUID is required.")); }
 @ExceptionHandler(ResourceNotFoundException.class)
 public ResponseEntity<?> missing(ResourceNotFoundException ex) { return ResponseEntity.status(404).body(Map.of("message",ex.getMessage())); }
 @ExceptionHandler(AccessDeniedException.class)
 public ResponseEntity<?> denied(AccessDeniedException ex) { return ResponseEntity.status(403).body(Map.of("message","Access denied")); }
 @ExceptionHandler({IllegalArgumentException.class, org.springframework.web.bind.MethodArgumentNotValidException.class, org.springframework.http.converter.HttpMessageNotReadableException.class})
 public ResponseEntity<?> invalid(Exception ex) { return ResponseEntity.badRequest().body(Map.of("message","Invalid request. Check the submitted fields.")); }
 @ExceptionHandler(org.springframework.dao.DataIntegrityViolationException.class)
 public ResponseEntity<?> conflict(Exception ex) { return ResponseEntity.status(409).body(Map.of("message","The requested change conflicts with existing data.")); }
 @ExceptionHandler(Exception.class)
 public ResponseEntity<?> unexpected(Exception ex) { return ResponseEntity.status(500).body(Map.of("message","An unexpected server error occurred.")); }
}
