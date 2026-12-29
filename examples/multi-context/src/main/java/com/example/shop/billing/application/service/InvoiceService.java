package com.example.shop.billing.application.service;

import com.example.shop.billing.application.port.in.CreateInvoiceCommand;
import com.example.shop.billing.application.port.in.FindInvoiceByOrderQuery;
import com.example.shop.billing.application.port.in.InvoiceManagement;
import com.example.shop.billing.application.port.in.InvoiceNotFoundException;
import com.example.shop.billing.application.port.out.InvoiceStore;
import com.example.shop.billing.domain.Invoice;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
public class InvoiceService implements InvoiceManagement {

    private final InvoiceStore invoiceStore;
    private final Clock clock;

    @Override
    @Transactional
    public void createInvoice(CreateInvoiceCommand command) {
        invoiceStore.save(Invoice.issue(command.orderId(), command.itemCount(), clock.instant()));
    }

    @Override
    @Transactional(readOnly = true)
    public Invoice findByOrder(FindInvoiceByOrderQuery query) {
        return invoiceStore.loadByOrderId(query.orderId())
                .orElseThrow(() -> new InvoiceNotFoundException(query.orderId()));
    }
}
