package com.example.shop.billing.application.port.in;

import java.util.UUID;

/** Thrown by the incoming ports when the invoice does not exist. The web adapter maps it to HTTP 404. */
public class InvoiceNotFoundException extends RuntimeException {

    public InvoiceNotFoundException(UUID orderId) {
        super("No invoice for order " + orderId);
    }
}
