package com.tezzar.mkopo.light.exception;

import com.tezzar.mkopo.light.controllerresponse.MessageAndResultResponse;
import feign.FeignException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.stream.Collectors;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<MessageAndResultResponse<Void>> handleNotFound(ResourceNotFoundException ex) {
        log.warn("Error  {}",ex.getMessage());
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(MessageAndResultResponse.success(null, ex.getMessage()));
    }

    @ExceptionHandler(DuplicateResourceException.class)
    public ResponseEntity<MessageAndResultResponse<Void>> handleDuplicate(DuplicateResourceException ex) {
        log.warn("Error  {}",ex.getMessage());

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(MessageAndResultResponse.success(null, ex.getMessage()));
    }

    @ExceptionHandler(BusinessValidationException.class)
    public ResponseEntity<MessageAndResultResponse<Void>> handleBusinessValidation(BusinessValidationException ex) {
        log.warn("Error  {}",ex.getMessage());

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(MessageAndResultResponse.success(null, ex.getMessage()));
    }

    @ExceptionHandler(InvalidLoanStateException.class)
    public ResponseEntity<MessageAndResultResponse<Void>> handleInvalidState(InvalidLoanStateException ex) {
        log.warn("Error  {}",ex.getMessage());

        return ResponseEntity
                .status(HttpStatus.UNPROCESSABLE_ENTITY)
                .body(MessageAndResultResponse.success(null, ex.getMessage()));
    }

    @ExceptionHandler(UnauthorizedOperationException.class)
    public ResponseEntity<MessageAndResultResponse<Void>> handleUnauthorized(UnauthorizedOperationException ex) {
        log.warn("Error  {}",ex.getMessage());

        return ResponseEntity
                .status(HttpStatus.FORBIDDEN)
                .body(MessageAndResultResponse.success(null, ex.getMessage()));
    }

    @ExceptionHandler(ServiceUnavailableException.class)
    public ResponseEntity<MessageAndResultResponse<Void>> handleServiceUnavailable(ServiceUnavailableException ex) {
        log.warn("Error  {}",ex.getMessage());

        return ResponseEntity
                .status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(MessageAndResultResponse.success(null, ex.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<MessageAndResultResponse<Void>> handleValidation(MethodArgumentNotValidException ex) {
        log.warn("Error  {}",ex.getMessage());

        String message = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(e -> e.getField() + ": " + e.getDefaultMessage())
                .collect(Collectors.joining(", "));
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(MessageAndResultResponse.success(null, message));
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<MessageAndResultResponse<Void>> handleMissingParam(MissingServletRequestParameterException ex) {
        log.warn("Error  {}",ex.getMessage());

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(MessageAndResultResponse.success(null, "Missing required parameter: " + ex.getParameterName()));
    }

    @ExceptionHandler(FeignException.NotFound.class)
    public ResponseEntity<MessageAndResultResponse<Void>> handleFeignNotFound(FeignException.NotFound ex) {
        log.warn("Error  {}",ex.getMessage());

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(MessageAndResultResponse.success(null, "Remote service resource not found"));
    }

    @ExceptionHandler(FeignException.class)
    public ResponseEntity<MessageAndResultResponse<Void>> handleFeignException(FeignException ex) {
        log.warn("Error  {}",ex.getMessage());

        return ResponseEntity
                .status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(MessageAndResultResponse.success(null, "A remote service is unavailable. Please try again later"));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<MessageAndResultResponse<Void>> handleDataIntegrityViolation(
            DataIntegrityViolationException ex) {
        log.warn("Data integrity error {}", ex.getMessage());
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(MessageAndResultResponse.success(
                        null,
                        "A record with the same unique reference already exists"));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<MessageAndResultResponse<Void>> handleGeneral(Exception ex) {
        log.warn("Error  {}",ex.getMessage());

        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(MessageAndResultResponse.success(null, "An unexpected error occurred: " + ex.getMessage()));
    }
}
