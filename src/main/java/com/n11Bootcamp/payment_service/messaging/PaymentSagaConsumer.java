package com.n11Bootcamp.payment_service.messaging;

import com.n11Bootcamp.payment_service.dto.CreatePaymentResponseDto;
import com.n11Bootcamp.payment_service.event.OrderCreatedEvent;
import com.n11Bootcamp.payment_service.event.PaymentFailedEvent;
import com.n11Bootcamp.payment_service.event.PaymentSucceededEvent;
import com.n11Bootcamp.payment_service.mapper.IyzicoPaymentMapper;
import com.n11Bootcamp.payment_service.service.PaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentSagaConsumer {

    private final PaymentService paymentService;
    private final PaymentOutboxPublisher paymentOutboxPublisher;
    private final IyzicoPaymentMapper iyzicoPaymentMapper;

    @KafkaListener(topics = "${app.kafka.topics.order-created}", groupId = "payment-service")
    public void consumeOrderCreated(OrderCreatedEvent event) {
        log.info("Order created event consumed: orderId={}, userId={}, cartId={}, amount={}, status={}",
                event.orderId(), event.userId(), event.cartId(), event.totalPrice(), event.status());
        try {
            CreatePaymentResponseDto paymentResponse = paymentService.createPaymentForOrder(event);
            if (isPaymentSuccessful(paymentResponse)) {
                PaymentSucceededEvent succeededEvent = iyzicoPaymentMapper.toPaymentSucceededEvent(event, paymentResponse);
                paymentOutboxPublisher.publishSucceeded(event, succeededEvent);
                return;
            }

            String reason = resolveFailureReason(paymentResponse);
            publishFailedEvent(event, reason);
        } catch (Exception ex) {
            String reason = ex.getMessage() == null || ex.getMessage().isBlank()
                    ? "Payment provider exception"
                    : ex.getMessage();
            publishFailedEvent(event, reason);
        }
    }

    private boolean isPaymentSuccessful(CreatePaymentResponseDto response) {
        if (response == null) {
            return false;
        }

        boolean statusSuccess = "success".equalsIgnoreCase(safeTrim(response.status()));
        boolean hasProviderError = hasText(response.errorCode()) || hasText(response.errorMessage()) || hasText(response.errorGroup());
        boolean hasPaymentId = hasText(response.paymentId());

        return statusSuccess && !hasProviderError && hasPaymentId;
    }

    private String resolveFailureReason(CreatePaymentResponseDto response) {
        if (response == null) {
            return "Payment response is null";
        }
        if (hasText(response.errorMessage())) {
            return response.errorMessage().trim();
        }
        if (hasText(response.errorCode())) {
            return "Payment error code: " + response.errorCode().trim();
        }
        if (hasText(response.status())) {
            return "Payment status: " + response.status().trim();
        }
        return "Payment failed with unknown reason";
    }

    private boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }

    private String safeTrim(String value) {
        return value == null ? null : value.trim();
    }

    private void publishFailedEvent(OrderCreatedEvent event, String reason) {
        PaymentFailedEvent failedEvent = iyzicoPaymentMapper.toPaymentFailedEvent(event, reason);
        paymentOutboxPublisher.publishFailed(event, failedEvent);
    }
}
