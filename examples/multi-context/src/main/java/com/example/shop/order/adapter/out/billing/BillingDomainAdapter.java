package com.example.shop.order.adapter.out.billing;

import com.example.shop.order.domain.Order;
import com.example.shop.order.application.port.out.InvoiceIssuer;
import com.example.shop.billing.application.port.in.CreateInvoiceCommand;
import com.example.shop.billing.application.port.in.InvoiceManagement;
import lombok.RequiredArgsConstructor;

/**
 * Joins the order context to the billing context of the same application: it implements order's outgoing
 * port and calls billing's incoming port directly, converting order types into billing's command.
 */
@RequiredArgsConstructor
class BillingDomainAdapter implements InvoiceIssuer {

    private final InvoiceManagement invoiceManagement;

    @Override
    public void createInvoiceFor(Order order) {
        int itemCount = order.getLines().stream().mapToInt(Order.Line::quantity).sum();
        invoiceManagement.createInvoice(new CreateInvoiceCommand(order.getId().value(), itemCount));
    }
}
