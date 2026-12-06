package com.acme.billing.application;

import jakarta.validation.constraints.NotNull;
import java.util.Optional;

public final class CustomerDirectory {

    public Optional<String> nameOf(@NotNull String customerId) {
        return customerId.isBlank() ? Optional.empty() : Optional.of("Customer " + customerId);
    }
}
