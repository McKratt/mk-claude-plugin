package com.example.shop.billing.application.service;

import com.example.shop.billing.domain.Invoice;
import com.example.shop.billing.application.port.in.CreateInvoiceCommand;
import com.example.shop.billing.application.port.in.FindInvoiceByOrderQuery;
import com.example.shop.billing.application.port.in.InvoiceManagement;
import com.example.shop.billing.application.port.out.InvoiceStore;
import com.example.shop.billing.application.port.out.TransactionRunner;
import java.time.Clock;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class InvoiceService implements InvoiceManagement {

    private final InvoiceStore invoiceStore;
    private final TransactionRunner transactionRunner;
    private final Clock clock;

    @Override
    public void createInvoice(CreateInvoiceCommand command) {
        transactionRunner.inTransaction(() -> {
            invoiceStore.save(Invoice.issue(command.orderId(), command.itemCount(), clock.instant()));
            return null;
        });
    }

    // A single read: no transaction needed.
    @Override
    public Optional<Invoice> findByOrder(FindInvoiceByOrderQuery query) {
        return invoiceStore.loadByOrderId(query.orderId());
    }
}
