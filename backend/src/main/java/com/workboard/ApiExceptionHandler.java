package com.workboard;

import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
class ApiExceptionHandler {
 private ResponseEntity<ErrorView> error(HttpStatus status,String code,String message,Map<String,String> fields){ return ResponseEntity.status(status).body(new ErrorView(code,message,LocalDateTime.now(),fields)); }
 @ExceptionHandler(MethodArgumentNotValidException.class) ResponseEntity<ErrorView> validation(MethodArgumentNotValidException e){ Map<String,String> fields=new LinkedHashMap<>(); e.getBindingResult().getFieldErrors().forEach(f->fields.putIfAbsent(f.getField(),f.getDefaultMessage())); return error(HttpStatus.BAD_REQUEST,"VALIDATION_ERROR","Please check the submitted fields.",fields); }
 @ExceptionHandler(ConstraintViolationException.class) ResponseEntity<ErrorView> constraint(ConstraintViolationException e){ return error(HttpStatus.BAD_REQUEST,"VALIDATION_ERROR",e.getMessage(),Map.of()); }
 @ExceptionHandler(EntityNotFoundException.class) ResponseEntity<ErrorView> notFound(EntityNotFoundException e){ return error(HttpStatus.NOT_FOUND,"NOT_FOUND",e.getMessage(),Map.of()); }
 @ExceptionHandler(AccessDeniedException.class) ResponseEntity<ErrorView> forbidden(AccessDeniedException e){ return error(HttpStatus.FORBIDDEN,"FORBIDDEN","You do not have permission to perform this action.",Map.of()); }
 @ExceptionHandler(IllegalArgumentException.class) ResponseEntity<ErrorView> badRequest(IllegalArgumentException e){ return error(HttpStatus.BAD_REQUEST,"BAD_REQUEST",e.getMessage(),Map.of()); }
 @ExceptionHandler(DataIntegrityViolationException.class) ResponseEntity<ErrorView> conflict(DataIntegrityViolationException e){ return error(HttpStatus.CONFLICT,"CONFLICT","The request conflicts with existing data.",Map.of()); }
 @ExceptionHandler(ResponseStatusException.class) ResponseEntity<ErrorView> status(ResponseStatusException e){ HttpStatus status=HttpStatus.valueOf(e.getStatusCode().value());return error(status,"REQUEST_REJECTED",e.getReason()==null?"The request was rejected.":e.getReason(),Map.of()); }
 @ExceptionHandler(HttpMessageNotReadableException.class) ResponseEntity<ErrorView> unreadable(HttpMessageNotReadableException e){ return error(HttpStatus.BAD_REQUEST,"BAD_REQUEST","The request body is missing or malformed.",Map.of()); }
 @ExceptionHandler(Exception.class) ResponseEntity<ErrorView> unexpected(Exception e){ return error(HttpStatus.INTERNAL_SERVER_ERROR,"INTERNAL_ERROR","Something went wrong. Please try again.",Map.of()); }
}
