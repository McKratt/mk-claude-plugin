package com.example.shop.billing.application.port.in;

import com.example.shop.billing.domain.Invoice;

/** Every use case of the Invoice object: one incoming port, one method per use case. */
public interface InvoiceManagement {

    void createInvoice(CreateInvoiceCommand command);

    /** @throws InvoiceNotFoundException when the order has no invoice */
    Invoice findByOrder(FindInvoiceByOrderQuery query);
}
