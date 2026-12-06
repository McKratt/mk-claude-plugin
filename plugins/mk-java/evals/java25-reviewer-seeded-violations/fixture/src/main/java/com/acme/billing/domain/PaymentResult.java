package com.acme.billing.domain;

public sealed interface PaymentResult
        permits PaymentResult.Succeeded, PaymentResult.Declined, PaymentResult.Errored {

    record Succeeded(String transactionId, long amountInCents) implements PaymentResult {}

    record Declined(String reasonCode, String message) implements PaymentResult {}

    record Errored(Exception cause) implements PaymentResult {}
}
