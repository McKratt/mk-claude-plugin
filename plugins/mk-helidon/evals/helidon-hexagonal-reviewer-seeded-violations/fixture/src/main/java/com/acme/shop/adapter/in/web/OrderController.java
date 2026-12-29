package com.acme.shop.adapter.in.web;

import com.acme.shop.application.port.in.OrderLookup;
import com.acme.shop.application.port.in.OrderPlacement;
import com.acme.shop.application.port.in.PlaceOrderCommand;
import io.helidon.http.Status;
import io.helidon.webserver.http.HttpRules;
import io.helidon.webserver.http.HttpService;
import io.helidon.webserver.http.ServerRequest;
import io.helidon.webserver.http.ServerResponse;

import java.util.UUID;

class OrderController implements HttpService {

    private final OrderPlacement placeOrder;

    private final OrderLookup findOrder;

    OrderController(OrderPlacement placeOrder, OrderLookup findOrder) {
        this.placeOrder = placeOrder;
        this.findOrder = findOrder;
    }

    @Override
    public void routing(HttpRules rules) {
        rules.post("/", this::place);
        rules.get("/{id}", this::find);
    }

    private void place(ServerRequest request, ServerResponse response) {
        var customerId = request.query().get("customerId");
        var productId = request.query().get("productId");
        response.send(placeOrder.place(new PlaceOrderCommand(customerId, productId)).toString());
    }

    private void find(ServerRequest request, ServerResponse response) {
        var id = UUID.fromString(request.path().pathParameters().get("id"));
        findOrder.find(id).ifPresentOrElse(
                order -> response.send(order.getId().toString()),
                () -> response.status(Status.NOT_FOUND_404).send());
    }
}
