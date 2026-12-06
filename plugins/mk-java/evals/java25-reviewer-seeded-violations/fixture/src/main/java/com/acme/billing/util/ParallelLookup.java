package com.acme.billing.util;

import com.acme.billing.domain.PaymentResult;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import org.jspecify.annotations.NullMarked;

/** Loads the pieces of a customer page in parallel and reports payment outcomes. */
@NullMarked
public final class ParallelLookup {

    private static final ScopedValue<String> TRACE_ID = ScopedValue.newInstance();

    private final Executor auditExecutor;

    /** The executor is the one managed by the framework, injected for fire-and-forget audit work. */
    public ParallelLookup(Executor auditExecutor) {
        this.auditExecutor = auditExecutor;
    }

    public record Page(String name, List<String> invoices) {
        public Page {
            invoices = List.copyOf(invoices);
        }
    }

    public Optional<Page> load(String traceId, String customerId) throws Exception {
        return ScopedValue.where(TRACE_ID, traceId).call(() -> {
            var trace = TRACE_ID.get();
            auditExecutor.execute(() -> audit(trace, customerId));
            try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
                var name = executor.submit(() -> "Customer " + customerId);
                var invoices = executor.submit(() -> List.of("INV-1", "INV-2"));
                return customerId.isBlank()
                        ? Optional.<Page>empty()
                        : Optional.of(new Page(name.get(), invoices.get()));
            }
        });
    }

    public String describe(PaymentResult result) {
        return switch (result) {
            case PaymentResult.Succeeded(var id, _) -> "paid " + id;
            case PaymentResult.Declined(var code, _) -> "declined " + code;
            case PaymentResult.Errored(var cause) -> "error " + cause.getMessage();
        };
    }

    private void audit(String trace, String customerId) {
        System.out.println(trace + " " + customerId);
    }
}
