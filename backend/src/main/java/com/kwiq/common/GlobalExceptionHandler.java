package com.kwiq.common;
import java.time.Instant;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
@RestControllerAdvice
public class GlobalExceptionHandler {
  private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(GlobalExceptionHandler.class);
  private ResponseEntity<Map<String,Object>> body(HttpStatus s,String m){ return ResponseEntity.status(s).body(Map.of("status",s.value(),"error",m,"timestamp",Instant.now().toString())); }
  @ExceptionHandler(ApiException.class) public ResponseEntity<Map<String,Object>> api(ApiException e){ return body(e.status,e.getMessage()); }
  @ExceptionHandler(MethodArgumentNotValidException.class) public ResponseEntity<Map<String,Object>> val(MethodArgumentNotValidException e){
    log.warn("Validation error: {}", e.getBindingResult().getFieldErrors().stream().map(f->f.getField()+" "+f.getDefaultMessage()).findFirst().orElse("Invalid request"));
    return body(HttpStatus.BAD_REQUEST, e.getBindingResult().getFieldErrors().stream().map(f->f.getField()+" "+f.getDefaultMessage()).findFirst().orElse("Invalid request")); }
  @ExceptionHandler(Exception.class) public ResponseEntity<Map<String,Object>> other(Exception e){
    log.error("Unhandled exception", e);
  return body(HttpStatus.INTERNAL_SERVER_ERROR,"Something went wrong");
}
}
