package com.n11Bootcamp.payment_service.mapper;

import com.iyzipay.IyzipayResource;
import com.iyzipay.model.*;
import com.iyzipay.request.CreatePaymentRequest;
import com.n11Bootcamp.payment_service.dto.CreatePaymentRequestDto;
import com.n11Bootcamp.payment_service.dto.CreatePaymentResponseDto;
import com.n11Bootcamp.payment_service.dto.OrderResponseDto;
import com.n11Bootcamp.payment_service.event.OrderCreatedEvent;
import com.n11Bootcamp.payment_service.event.PaymentFailedEvent;
import com.n11Bootcamp.payment_service.event.PaymentSucceededEvent;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Component
@Primary
public class IyzicoPaymentMapperManualImpl implements IyzicoPaymentMapper {

    @Override
    public CreatePaymentRequest toCreatePaymentRequest(CreatePaymentRequestDto request, OrderResponseDto order, PaymentCard paymentCard) {
        CreatePaymentRequest target = new CreatePaymentRequest();
        target.setLocale(Locale.TR.getValue());
        target.setConversationId(order.id());
        target.setPrice(order.totalPrice());
        target.setPaidPrice(order.totalPrice());
        target.setCurrency(Currency.TRY.name());
        target.setInstallment(request.getInstallment());
        target.setBasketId(order.cartId());
        target.setPaymentChannel(PaymentChannel.WEB.name());
        target.setPaymentGroup(PaymentGroup.PRODUCT.name());
        target.setPaymentCard(paymentCard);
        target.setBuyer(toBuyer(order));
        target.setShippingAddress(toAddress(order));
        target.setBillingAddress(toAddress(order));
        target.setBasketItems(toBasketItems(order));
        return target;
    }

    @Override
    public CreatePaymentRequest toCreatePaymentRequest(OrderCreatedEvent event, PaymentCard paymentCard) {
        CreatePaymentRequest target = new CreatePaymentRequest();
        target.setLocale(Locale.TR.getValue());
        target.setConversationId(event.orderId().toString());
        target.setPrice(event.totalPrice());
        target.setPaidPrice(event.totalPrice());
        target.setCurrency(Currency.TRY.name());
        target.setInstallment(1);
        target.setBasketId(event.cartId().toString());
        target.setPaymentChannel(PaymentChannel.WEB.name());
        target.setPaymentGroup(PaymentGroup.PRODUCT.name());
        target.setPaymentCard(paymentCard);
        target.setBuyer(toBuyer(event));
        target.setShippingAddress(toAddress(event));
        target.setBillingAddress(toAddress(event));
        target.setBasketItems(toBasketItems(event));
        return target;
    }

    @Override
    public Buyer toBuyer(OrderResponseDto source) {
        Buyer buyer = new Buyer();
        buyer.setId(source.userId());
        buyer.setName(extractName(source.userFullName()));
        buyer.setSurname(extractSurname(source.userFullName()));
        buyer.setGsmNumber(normalizePhone(source.phoneNumber()));
        buyer.setEmail(source.userEmail());
        buyer.setIdentityNumber("11111111111");
        buyer.setRegistrationAddress(source.address());
        buyer.setCity("Bursa");
        buyer.setCountry("Turkey");
        buyer.setZipCode("16000");
        buyer.setIp("127.0.0.1");
        return buyer;
    }

    @Override
    public Buyer toBuyer(OrderCreatedEvent source) {
        Buyer buyer = new Buyer();
        buyer.setId(source.userId().toString());
        buyer.setName(extractName(source.userFullName()));
        buyer.setSurname(extractSurname(source.userFullName()));
        buyer.setGsmNumber(normalizePhone(source.phoneNumber()));
        buyer.setEmail(source.userEmail());
        buyer.setIdentityNumber("11111111111");
        buyer.setRegistrationAddress(source.address());
        buyer.setCity("Bursa");
        buyer.setCountry("Turkey");
        buyer.setZipCode("16000");
        buyer.setIp("127.0.0.1");
        return buyer;
    }

    @Override
    public Address toAddress(OrderResponseDto source) {
        Address address = new Address();
        address.setContactName(source.userFullName());
        address.setCity("Istanbul");
        address.setCountry("Turkey");
        address.setAddress(source.address());
        address.setZipCode("34000");
        return address;
    }

    @Override
    public Address toAddress(OrderCreatedEvent source) {
        Address address = new Address();
        address.setContactName(source.userFullName());
        address.setCity("Istanbul");
        address.setCountry("Turkey");
        address.setAddress(source.address());
        address.setZipCode("34000");
        return address;
    }

    @Override
    public CreatePaymentResponseDto toCreatePaymentResponseDto(Payment payment, IyzipayResource resource) {
        return new CreatePaymentResponseDto(
                payment.getStatus(),
                payment.getPaymentId(),
                payment.getConversationId(),
                payment.getPrice(),
                payment.getPaidPrice(),
                payment.getCurrency(),
                payment.getAuthCode(),
                payment.getPhase(),
                payment.getFraudStatus(),
                resource.getErrorCode(),
                resource.getErrorMessage(),
                resource.getErrorGroup()
        );
    }

    @Override
    public PaymentSucceededEvent toPaymentSucceededEvent(OrderCreatedEvent event, CreatePaymentResponseDto paymentResponse) {
        return new PaymentSucceededEvent(
                event.orderId(),
                event.userId(),
                event.cartId(),
                event.totalPrice(),
                paymentResponse.paymentId(),
                LocalDateTime.now(),
                "SUCCEEDED"
        );
    }

    @Override
    public PaymentFailedEvent toPaymentFailedEvent(OrderCreatedEvent event, String reason) {
        return new PaymentFailedEvent(
                event.orderId(),
                event.userId(),
                event.cartId(),
                event.totalPrice() == null ? BigDecimal.ZERO : event.totalPrice(),
                reason,
                LocalDateTime.now(),
                "FAILED"
        );
    }
}
