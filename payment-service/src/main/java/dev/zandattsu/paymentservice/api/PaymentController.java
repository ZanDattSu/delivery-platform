package dev.zandattsu.paymentservice.api;

import dev.zandattsu.paymentservice.service.PaymentService;
import dev.zandattsu.platform.http.payment.CreatePaymentRequestDto;
import dev.zandattsu.platform.http.payment.CreatePaymentResponseDto;
import dev.zandattsu.paymentservice.domain.PaymentMapper;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@AllArgsConstructor
@RequestMapping("api/payments")
public class PaymentController {

    private final PaymentService paymentService;
    private final PaymentMapper paymentMapper;

    @PostMapping
    public CreatePaymentResponseDto create(
            @Valid @RequestBody CreatePaymentRequestDto requestDto
    ) {
        log.info("Received request: paymentRequest={}", requestDto);
        var payment = paymentService.create(paymentMapper.toEntity(requestDto));
        return paymentMapper.toResponseDto(payment);
    }
}
