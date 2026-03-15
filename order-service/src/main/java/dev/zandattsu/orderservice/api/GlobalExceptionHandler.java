package dev.zandattsu.orderservice.api;

import dev.zandattsu.orderservice.exception.*;
import dev.zandattsu.platform.http.ErrorResponseDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;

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
}
