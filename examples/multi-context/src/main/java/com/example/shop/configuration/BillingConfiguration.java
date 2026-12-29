package com.example.shop.configuration;

import com.example.shop.billing.application.port.in.InvoiceManagement;
import com.example.shop.billing.application.port.out.InvoiceStore;
import com.example.shop.billing.application.service.InvoiceService;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class BillingConfiguration {

    @Bean
    InvoiceManagement invoiceManagement(InvoiceStore invoiceStore, Clock clock) {
        return new InvoiceService(invoiceStore, clock);
    }
}
