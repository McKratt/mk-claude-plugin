package com.acme.shop.domain.event;

public interface EventEmitter {

    void emit(OrderPlaced event);
}
