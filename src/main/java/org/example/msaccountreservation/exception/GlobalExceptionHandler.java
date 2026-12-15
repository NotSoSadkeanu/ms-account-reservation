package org.example.msaccountreservation.exception;

import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.example.msaccountreservation.dto.ErrorResponse;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import com.fasterxml.jackson.databind.JsonMappingException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log =
            LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ClientAlreadyExistsException.class)
    public ResponseEntity<ErrorResponse> handleClientAlreadyExists(
            ClientAlreadyExistsException exception) {
        ErrorResponse errorResponse = new ErrorResponse(
                ErrorResponse.ErrorCodeEnum.CLIENT_ALREADY_EXISTS,
                exception.getMessage(),
                HttpStatus.CONFLICT.value()
        );
        log.warn("Client already exists: {}", exception.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(errorResponse);
    }

    @ExceptionHandler(ClientNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleClientNotFound(
            ClientNotFoundException exception
    ) {
        ErrorResponse errorResponse = new ErrorResponse(
                ErrorResponse.ErrorCodeEnum.CLIENT_NOT_FOUND,
                exception.getMessage(),
                HttpStatus.NOT_FOUND.value()
        );
        log.info("Client not found: {}", exception.getMessage());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(errorResponse);
    }

    @ExceptionHandler(ClientHasActiveAccountsException.class)
    public ResponseEntity<ErrorResponse> handleClientHasActiveAccounts(ClientHasActiveAccountsException exception) {
        ErrorResponse errorResponse = new ErrorResponse(
                ErrorResponse.ErrorCodeEnum.CLIENT_HAS_ACTIVE_ACCOUNTS,
                exception.getMessage(),
                HttpStatus.CONFLICT.value());
        log.warn("Can't delete client with active accounts: {}", exception.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(errorResponse);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleMethodArgumentNotValid(MethodArgumentNotValidException exception) {
        String errorDescription = exception.getBindingResult()
                .getFieldErrors()
                .stream()
                .findFirst()
                .map(DefaultMessageSourceResolvable::getDefaultMessage)
                .orElse("Request validation failed");
        ErrorResponse errorResponse = new ErrorResponse(
                ErrorResponse.ErrorCodeEnum.VALIDATION_ERROR,
                errorDescription,
                HttpStatus.BAD_REQUEST.value());
        log.warn("Fields validation error: {}", errorDescription);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleHttpMessageNotReadable(HttpMessageNotReadableException exception) {
        Throwable cause = exception.getMostSpecificCause();
        String errorDescription = cause instanceof JsonMappingException
                ? ((JsonMappingException) cause).getOriginalMessage()
                : "Request format error";
        ErrorResponse errorResponse = new ErrorResponse(ErrorResponse.ErrorCodeEnum.VALIDATION_ERROR,
                errorDescription, HttpStatus.BAD_REQUEST.value());
        log.warn("Incorrect JSON: {}", errorDescription);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
    }
}