package dev.zandattsu.paymentservice.service;

import dev.zandattsu.paymentservice.domain.PaymentJpaRepository;
import dev.zandattsu.paymentservice.entity.Payment;
import dev.zandattsu.platform.http.payment.PaymentMethod;
import dev.zandattsu.platform.http.payment.PaymentStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@RequiredArgsConstructor
@Service
public class PaymentService {
    private final PaymentJpaRepository paymentJpaRepository;

    public Payment create(Payment payment) {
        var existing = paymentJpaRepository.findByOrderId(payment.getOrderId());
        if (existing.isPresent()) {
            log.info("Payment already exists for orderId: {}", payment.getOrderId());
            return existing.get();
        }

        var status = payment.getPaymentMethod() == PaymentMethod.SPLIT
                ? PaymentStatus.PAYMENT_FAILED
                : PaymentStatus.PAYMENT_SUCCEEDED;

        payment.setPaymentStatus(status);
        log.info("Payment created: status={}", status);

        return paymentJpaRepository.save(payment);
    }
}
