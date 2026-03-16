package dev.zandattsu.apigateway.api;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class FallbackController {
    @GetMapping("/fallback/orders")
    public ResponseEntity<String> ordersFallback() {
        return ResponseEntity
                .status(HttpStatus.SERVICE_UNAVAILABLE)
                .body("Order service is temporarily unavailable");
    }

    @GetMapping("/fallback/payments")
    public ResponseEntity<String> paymentsFallback() {
        return ResponseEntity
                .status(HttpStatus.SERVICE_UNAVAILABLE)
                .body("Payment service is temporarily unavailable");
    }

    @GetMapping("/fallback/delivery")
    public ResponseEntity<String> deliveryFallback() {
        return ResponseEntity
                .status(HttpStatus.SERVICE_UNAVAILABLE)
                .body("Delivery service is temporarily unavailable");
    }
}
