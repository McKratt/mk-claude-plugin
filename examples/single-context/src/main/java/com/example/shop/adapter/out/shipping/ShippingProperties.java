package com.example.shop.adapter.out.shipping;

import java.net.URI;
import java.util.Objects;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Settings of the shipping API, bound from the {@code shipping} prefix of application.yaml. */
@ConfigurationProperties(prefix = "shipping")
record ShippingProperties(URI baseUrl) {

    ShippingProperties {
        Objects.requireNonNull(baseUrl, "shipping.base-url must be set");
    }
}
