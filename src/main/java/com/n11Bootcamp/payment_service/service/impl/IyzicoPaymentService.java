package com.n11Bootcamp.payment_service.service.impl;

import com.iyzipay.IyzipayResource;
import com.iyzipay.Options;
import com.iyzipay.model.*;
import com.iyzipay.request.CreatePaymentRequest;
import com.n11Bootcamp.payment_service.config.IyzicoProperties;
import com.n11Bootcamp.payment_service.dto.CreatePaymentRequestDto;
import com.n11Bootcamp.payment_service.dto.CreatePaymentResponseDto;
import com.n11Bootcamp.payment_service.dto.OrderCreateRequestDto;
import com.n11Bootcamp.payment_service.dto.OrderResponseDto;
import com.n11Bootcamp.payment_service.service.PaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;

@Service
@RequiredArgsConstructor
public class IyzicoPaymentService implements PaymentService {

    private final IyzicoProperties iyzicoProperties;
    private final RestClient orderServiceRestClient;

    @Override
    public CreatePaymentResponseDto createPayment(CreatePaymentRequestDto request, String authorizationHeader) {
        OrderResponseDto order = orderServiceRestClient.post()
                .uri("/api/v1/orders")
                .header(HttpHeaders.AUTHORIZATION, authorizationHeader)
                .body(OrderCreateRequestDto.builder().keycloakUserId(request.getKeycloakUserId()).build())
                .retrieve()
                .body(OrderResponseDto.class);

        if (order == null) {
            throw new IllegalStateException("Order service response is null");
        }

        Options options = new Options();
        options.setApiKey(iyzicoProperties.apiKey());
        options.setSecretKey(iyzicoProperties.secretKey());
        options.setBaseUrl(iyzicoProperties.baseUrl());

        CreatePaymentRequest iyzicoRequest = new CreatePaymentRequest();
        iyzicoRequest.setLocale(Locale.TR.getValue());
        iyzicoRequest.setConversationId(order.id());
        iyzicoRequest.setPrice(order.totalPrice());
        iyzicoRequest.setPaidPrice(order.totalPrice());
        iyzicoRequest.setCurrency(Currency.TRY.name());
        iyzicoRequest.setInstallment(request.getInstallment());
        iyzicoRequest.setBasketId(order.cartId());
        iyzicoRequest.setPaymentChannel(PaymentChannel.WEB.name());
        iyzicoRequest.setPaymentGroup(PaymentGroup.PRODUCT.name());

        iyzicoRequest.setPaymentCard(defaultPaymentCard());
        iyzicoRequest.setBuyer(mapBuyer(order));
        iyzicoRequest.setShippingAddress(mapAddress(order));
        iyzicoRequest.setBillingAddress(mapAddress(order));
        iyzicoRequest.setBasketItems(mapBasketItems(order));

        Payment payment = Payment.create(iyzicoRequest, options);
        return mapResponse(payment);
    }

    private PaymentCard defaultPaymentCard() {
        PaymentCard card = new PaymentCard();
        card.setCardHolderName("John Doe");
        card.setCardNumber("5528790000000008");
        card.setExpireMonth("12");
        card.setExpireYear("2030");
        card.setCvc("123");
        card.setRegisterCard(0);
        return card;
    }

    private Buyer mapBuyer(OrderResponseDto source) {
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

    private Address mapAddress(OrderResponseDto source) {
        Address address = new Address();
        address.setContactName(source.userFullName());
        address.setCity("Istanbul");
        address.setCountry("Turkey");
        address.setAddress(source.address());
        address.setZipCode("34000");
        return address;
    }

    private List<BasketItem> mapBasketItems(OrderResponseDto source) {
        BasketItem basketItem = new BasketItem();
        basketItem.setId(source.cartId());
        basketItem.setName("Order Payment");
        basketItem.setCategory1("Order");
        basketItem.setCategory2("General");
        basketItem.setItemType(BasketItemType.PHYSICAL.name());
        basketItem.setPrice(source.totalPrice());
        return List.of(basketItem);
    }

    private String extractName(String fullName) {
        if (fullName == null || fullName.isBlank()) return "User";
        String[] parts = fullName.trim().split("\\s+");
        return parts[0];
    }

    private String extractSurname(String fullName) {
        if (fullName == null || fullName.isBlank()) return "Customer";
        String[] parts = fullName.trim().split("\\s+");
        return parts.length > 1 ? parts[parts.length - 1] : "Customer";
    }

    private String normalizePhone(String phone) {
        if (phone == null || phone.isBlank()) return "+905000000000";
        String digits = phone.replaceAll("\\D", "");
        if (digits.startsWith("90")) return "+" + digits;
        if (digits.startsWith("0")) return "+9" + digits;
        return "+90" + digits;
    }

    private CreatePaymentResponseDto mapResponse(Payment payment) {
        IyzipayResource resource = payment;
        return CreatePaymentResponseDto.builder()
                .status(payment.getStatus())
                .paymentId(payment.getPaymentId())
                .conversationId(payment.getConversationId())
                .price(payment.getPrice())
                .paidPrice(payment.getPaidPrice())
                .currency(payment.getCurrency())
                .authCode(payment.getAuthCode())
                .phase(payment.getPhase())
                .fraudStatus(payment.getFraudStatus())
                .errorCode(resource.getErrorCode())
                .errorMessage(resource.getErrorMessage())
                .errorGroup(resource.getErrorGroup())
                .build();
    }
}
