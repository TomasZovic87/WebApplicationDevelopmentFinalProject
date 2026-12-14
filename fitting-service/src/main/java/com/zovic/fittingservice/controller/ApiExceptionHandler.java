package com.zovic.fittingservice.controller;

import com.zovic.fittingservice.dto.ApiError;
import com.zovic.fittingservice.model.ClubType;
import com.zovic.fittingservice.service.FittingNotFoundException;
import jakarta.validation.ConstraintViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

/** Every error leaves the API as clean JSON (ApiError) instead of an HTML page or a stack trace. */
@RestControllerAdvice
public class ApiExceptionHandler {

    private static final String CLUB_TYPES = Arrays.toString(ClubType.values());

    /** @Valid body failed: list every field and its message. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> invalidBody(MethodArgumentNotValidException ex) {
        Map<String, String> fields = new LinkedHashMap<>();
        for (FieldError fe : ex.getBindingResult().getFieldErrors()) {
            // the cross-field smash check is reported against ball speed
            String field = "ballSpeedRealistic".equals(fe.getField()) ? "ballSpeedMph" : fe.getField();
            fields.putIfAbsent(field, fe.getDefaultMessage());
        }
        ApiError body = new ApiError(LocalDateTime.now(), 400, "Bad Request",
                "Validation failed for " + fields.size() + " field(s).", fields);
        return ResponseEntity.badRequest().body(body);
    }

    @ExceptionHandler(FittingNotFoundException.class)
    public ResponseEntity<ApiError> notFound(FittingNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ApiError.of(404, "Not Found", ex.getMessage()));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> unreadable(HttpMessageNotReadableException ex) {
        return badRequest("The JSON body could not be read. Check the syntax and that clubType is one of " + CLUB_TYPES + ".");
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiError> typeMismatch(MethodArgumentTypeMismatchException ex) {
        String hint = ex.getRequiredType() == ClubType.class ? " Use one of " + CLUB_TYPES + "." : "";
        return badRequest("Invalid value '" + ex.getValue() + "' for parameter '" + ex.getName() + "'." + hint);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiError> missingParam(MissingServletRequestParameterException ex) {
        return badRequest("Missing required parameter '" + ex.getParameterName() + "'.");
    }

    /** Range checks on /recommend query parameters. */
    @ExceptionHandler({HandlerMethodValidationException.class, ConstraintViolationException.class})
    public ResponseEntity<ApiError> paramOutOfRange(Exception ex) {
        return badRequest("One or more parameters are out of range: clubSpeed 40-150, ballSpeed 40-220, "
                + "launch -5 to 45, spin 500-12000.");
    }

    private static ResponseEntity<ApiError> badRequest(String message) {
        return ResponseEntity.badRequest().body(ApiError.of(400, "Bad Request", message));
    }
}
