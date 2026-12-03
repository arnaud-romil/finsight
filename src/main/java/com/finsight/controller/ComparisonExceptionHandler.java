package com.finsight.controller;

import com.finsight.service.SymbolAlreadyExistsException;
import com.finsight.service.SymbolNotFoundException;
import java.util.Map;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class ComparisonExceptionHandler {

    private static final String ERROR_KEY = "error";

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> handleIllegalArgument(IllegalArgumentException exception) {
        return Map.of(ERROR_KEY, exception.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> handleValidation(MethodArgumentNotValidException exception) {
        String message = exception.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(error -> error.getField() + " " + error.getDefaultMessage())
                .orElse("Invalid request.");
        return Map.of(ERROR_KEY, message);
    }

    @ExceptionHandler(SymbolAlreadyExistsException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public Map<String, String> handleSymbolAlreadyExists(SymbolAlreadyExistsException exception) {
        return Map.of(ERROR_KEY, exception.getMessage());
    }

    @ExceptionHandler(DuplicateKeyException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public Map<String, String> handleDuplicateKey(DuplicateKeyException exception) {
        return Map.of(ERROR_KEY, "A symbol with the same code or ISIN already exists.");
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> handleMissingParameter(MissingServletRequestParameterException exception) {
        return Map.of(ERROR_KEY, "Missing required parameter: " + exception.getParameterName());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> handleTypeMismatch(MethodArgumentTypeMismatchException exception) {
        return Map.of(ERROR_KEY, "Invalid value for parameter: " + exception.getName() + ". Expected type: "
                + exception.getRequiredType().getSimpleName());
    }

    @ExceptionHandler(SymbolPriceImportController.ImportUnavailableException.class)
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    public Map<String, String> handleImportUnavailable(
            SymbolPriceImportController.ImportUnavailableException exception) {
        return Map.of(ERROR_KEY, exception.getMessage());
    }

    @ExceptionHandler(SymbolNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public Map<String, String> handleSymbolNotFound(SymbolNotFoundException exception) {
        return Map.of(ERROR_KEY, exception.getMessage());
    }
}
