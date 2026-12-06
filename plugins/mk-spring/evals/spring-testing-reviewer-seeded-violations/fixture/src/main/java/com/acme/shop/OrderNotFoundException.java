package com.acme.shop;

import java.util.UUID;

class OrderNotFoundException extends RuntimeException {

    OrderNotFoundException(UUID id) {
        super("Order " + id + " not found");
    }
}
