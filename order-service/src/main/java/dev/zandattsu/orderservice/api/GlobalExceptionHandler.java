package dev.zandattsu.orderservice.api;

import dev.zandattsu.orderservice.exception.*;
import dev.zandattsu.platform.http.ErrorResponseDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(OrderNotFoundException.class)
    public ResponseEntity<ErrorResponseDto> handleOrderNotFound(OrderNotFoundException ex) {
        return buildErrorResponce(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", ex.getMessage());
    }

    @ExceptionHandler(OrderItemNotFoundException.class)
    public ResponseEntity<ErrorResponseDto> handleOrderItemNotFound(OrderItemNotFoundException ex) {
        return buildErrorResponce(HttpStatus.NOT_FOUND, "ORDER_ITEM_NOT_FOUND", ex.getMessage());
    }

    @ExceptionHandler(InvalidOrderStateException.class)
    public ResponseEntity<ErrorResponseDto> handleInvalidOrderState(InvalidOrderStateException ex) {
        return buildErrorResponce(HttpStatus.CONFLICT, "INVALID_ORDER_STATE", ex.getMessage());
    }

    @ExceptionHandler(PaymentServiceException.class)
    public ResponseEntity<ErrorResponseDto> handlePaymentServiceException(PaymentServiceException ex) {
        return buildErrorResponce(HttpStatus.BAD_GATEWAY, ex.getCode(), ex.getMessage());
    }

    @ExceptionHandler(OrderAlreadyCancelledException.class)
    public ResponseEntity<ErrorResponseDto> handlePaymentServiceException(OrderAlreadyCancelledException ex) {
        return buildErrorResponce(HttpStatus.CONFLICT, "ORDER_ALREADY_CANCELLED", ex.getMessage());
    }

    @ExceptionHandler(OrderCancellationNotAllowedException.class)
    public ResponseEntity<ErrorResponseDto> handlePaymentServiceException(OrderCancellationNotAllowedException ex) {
        return buildErrorResponce(HttpStatus.CONFLICT, "OrderCancellationNotAllowedException", ex.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponseDto> handleValidation(MethodArgumentNotValidException ex) {
        String details = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(this::formatFieldError)
                .collect(Collectors.joining("; "));

        if (details.isBlank()) {
            details = "Validation failed";
        }

        return buildErrorResponce(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", details);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponseDto> handleNotReadable(HttpMessageNotReadableException ex) {
        ex.getMostSpecificCause();
        String details = ex.getMostSpecificCause().getMessage();

        if (details != null && details.contains("Required request body is missing")) {
            details = "Request body is required";
        }

        return buildErrorResponce(HttpStatus.BAD_REQUEST, "MALFORMED_REQUEST", details);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponseDto> handleMethodNotSupported(HttpRequestMethodNotSupportedException ex) {
        String supported = ex.getSupportedMethods() == null
                ? ""
                : String.join(", ", ex.getSupportedMethods());
        String details = "Method " + ex.getMethod() + " is not supported"
                + (supported.isBlank() ? "" : ". Supported methods: " + supported);
        return buildErrorResponce(HttpStatus.METHOD_NOT_ALLOWED, "METHOD_NOT_ALLOWED", details);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErrorResponseDto> handleMissingParameter(MissingServletRequestParameterException ex) {
        String details = "Missing required query parameter: " + ex.getParameterName();
        return buildErrorResponce(HttpStatus.BAD_REQUEST, "MISSING_REQUEST_PARAMETER", details);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponseDto> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        String expectedType = ex.getRequiredType() == null ? "unknown" : ex.getRequiredType().getSimpleName();
        String details = "Parameter '" + ex.getName() + "' must be of type " + expectedType;
        return buildErrorResponce(HttpStatus.BAD_REQUEST, "TYPE_MISMATCH", details);
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ErrorResponseDto> handleMediaTypeNotSupported(HttpMediaTypeNotSupportedException ex) {
        String details = "Unsupported Content-Type: " + ex.getContentType();
        return buildErrorResponce(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "UNSUPPORTED_MEDIA_TYPE", details);
    }

    @ExceptionHandler(BindException.class)
    public ResponseEntity<ErrorResponseDto> handleBindException(BindException ex) {
        String details = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(this::formatFieldError)
                .collect(Collectors.joining("; "));
        if (details.isBlank()) {
            details = "Binding failed";
        }
        return buildErrorResponce(HttpStatus.BAD_REQUEST, "BINDING_ERROR", details);
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ErrorResponseDto> handleMethodValidation(HandlerMethodValidationException ex) {
        String details = ex.getMessage();
        if (details.isBlank()) {
            details = "Method validation failed";
        }
        return buildErrorResponce(HttpStatus.BAD_REQUEST, "METHOD_VALIDATION_ERROR", details);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponseDto> handleUnexpected(Exception ex) {
        log.error("Unhandled exception", ex);
        return buildErrorResponce(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "INTERNAL_ERROR",
                ex.getMessage()
        );
    }

    private ResponseEntity<ErrorResponseDto> buildErrorResponce(
            HttpStatusCode status,
            String message,
            String detailedMessage
    ) {
        return ResponseEntity
                .status(status)
                .body(new ErrorResponseDto(
                        message,
                        detailedMessage,
                        LocalDateTime.now())
                );
    }

    private String formatFieldError(FieldError error) {
        return error.getField() + ": " + error.getDefaultMessage();
    }
}
