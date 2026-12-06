package com.example.shop.billing.application.port.in;

import com.example.shop.billing.domain.Invoice;

public interface InvoiceLookup {

    /** @throws InvoiceNotFoundException when the order has no invoice */
    Invoice findByOrder(FindInvoiceByOrderQuery query);
}
