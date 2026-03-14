package dev.zandattsu.paymentservice.domain;

import dev.zandattsu.paymentservice.entity.Payment;
import dev.zandattsu.platform.http.payment.CreatePaymentRequestDto;
import dev.zandattsu.platform.http.payment.CreatePaymentResponseDto;
import org.mapstruct.*;

@Mapper(unmappedTargetPolicy = ReportingPolicy.IGNORE, componentModel = MappingConstants.ComponentModel.SPRING)
public interface PaymentMapper {
    Payment toEntity(CreatePaymentRequestDto createPaymentRequestDto);

    @Mapping(source = "id", target = "paymentId")
    CreatePaymentResponseDto toResponseDto(Payment payment);
}