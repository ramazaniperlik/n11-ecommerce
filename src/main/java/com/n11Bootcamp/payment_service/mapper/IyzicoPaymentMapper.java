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

import java.math.BigDecimal;
import java.util.List;

public interface IyzicoPaymentMapper {

    CreatePaymentRequest toCreatePaymentRequest(CreatePaymentRequestDto request, OrderResponseDto order, PaymentCard paymentCard);

    CreatePaymentRequest toCreatePaymentRequest(OrderCreatedEvent event, PaymentCard paymentCard);

    Buyer toBuyer(OrderResponseDto source);

    Buyer toBuyer(OrderCreatedEvent source);

    Address toAddress(OrderResponseDto source);

    Address toAddress(OrderCreatedEvent source);

    default List<BasketItem> toBasketItems(OrderResponseDto source) {
        BasketItem basketItem = new BasketItem();
        basketItem.setId(source.cartId());
        basketItem.setName("Order Payment");
        basketItem.setCategory1("Order");
        basketItem.setCategory2("General");
        basketItem.setItemType(BasketItemType.PHYSICAL.name());
        basketItem.setPrice(source.totalPrice());
        return List.of(basketItem);
    }

    default List<BasketItem> toBasketItems(OrderCreatedEvent source) {
        BasketItem basketItem = new BasketItem();
        basketItem.setId(source.cartId().toString());
        basketItem.setName("Order Payment");
        basketItem.setCategory1("Order");
        basketItem.setCategory2("General");
        basketItem.setItemType(BasketItemType.PHYSICAL.name());
        basketItem.setPrice(source.totalPrice() == null ? BigDecimal.ZERO : source.totalPrice());
        return List.of(basketItem);
    }

    CreatePaymentResponseDto toCreatePaymentResponseDto(Payment payment, IyzipayResource resource);

    PaymentSucceededEvent toPaymentSucceededEvent(OrderCreatedEvent event, CreatePaymentResponseDto paymentResponse);

    PaymentFailedEvent toPaymentFailedEvent(OrderCreatedEvent event, String reason);

    default String extractName(String fullName) {
        if (fullName == null || fullName.isBlank()) return "User";
        String[] parts = fullName.trim().split("\\s+");
        return parts[0];
    }

    default String extractSurname(String fullName) {
        if (fullName == null || fullName.isBlank()) return "Customer";
        String[] parts = fullName.trim().split("\\s+");
        return parts.length > 1 ? parts[parts.length - 1] : "Customer";
    }

    default String normalizePhone(String phone) {
        if (phone == null || phone.isBlank()) return "+905000000000";
        String digits = phone.replaceAll("\\D", "");
        if (digits.startsWith("90")) return "+" + digits;
        if (digits.startsWith("0")) return "+9" + digits;
        return "+90" + digits;
    }
}