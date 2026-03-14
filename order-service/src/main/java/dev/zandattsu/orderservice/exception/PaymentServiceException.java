package dev.zandattsu.orderservice.exception;

import lombok.Getter;
import org.springframework.http.HttpStatusCode;

import java.util.UUID;

@Getter
public class PaymentServiceException extends RuntimeException {

    private final String code;

    private PaymentServiceException(String code, String detailedMessage, Throwable cause) {
        super(detailedMessage, cause);
        this.code = code;
    }

    public static PaymentServiceException upstreamError(UUID orderId, HttpStatusCode upstreamStatus, Throwable cause) {
        return new PaymentServiceException(
                "PAYMENT_SERVICE_ERROR",
                "Payment service returned status '%s' for order '%s'".formatted(upstreamStatus, orderId),
                cause
        );
    }

    public static PaymentServiceException unavailable(UUID orderId, Throwable cause) {
        return new PaymentServiceException(
                "PAYMENT_SERVICE_UNAVAILABLE",
                "Payment service request failed for order '%s'".formatted(orderId),
                cause
        );
    }
}
