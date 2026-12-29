package com.example.shop.billing.application.port.in;

import com.example.shop.billing.domain.Invoice;
import java.util.Optional;

/** Every use case of the Invoice object: one incoming port, one method per use case. */
public interface InvoiceManagement {

    void createInvoice(CreateInvoiceCommand command);

    Optional<Invoice> findByOrder(FindInvoiceByOrderQuery query);
}
