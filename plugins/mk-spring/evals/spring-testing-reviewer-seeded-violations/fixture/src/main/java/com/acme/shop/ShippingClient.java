package com.acme.shop;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.UUID;

@Component
class ShippingClient {

    private final RestClient restClient;

    ShippingClient(RestClient.Builder builder, @Value("${shipping.base-url}") String baseUrl) {
        this.restClient = builder.baseUrl(baseUrl).build();
    }

    void requestShipment(UUID orderId) {
        restClient.post().uri("/shipments").body(new ShipmentRequest(orderId.toString())).retrieve().toBodilessEntity();
    }

    record ShipmentRequest(String orderId) {
    }
}
