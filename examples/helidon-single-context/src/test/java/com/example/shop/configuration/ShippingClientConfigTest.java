package com.example.shop.configuration;

import static org.assertj.core.api.Assertions.assertThat;

import io.helidon.config.Config;
import io.helidon.config.ConfigSources;
import io.helidon.webclient.api.WebClient;
import java.time.Duration;
import org.junit.jupiter.api.Test;

class ShippingClientConfigTest {

    /** WebClient ignores an unknown key without a word and keeps its own, much longer, timeouts. */
    @Test
    void should_apply_the_configured_timeouts_to_the_shipping_client() {
        var config = Config.just(ConfigSources.classpath("application.yaml"));

        var client = WebClient.builder().config(config.get("shipping.client")).build();

        assertThat(client.prototype().connectTimeout()).contains(Duration.ofSeconds(2));
        assertThat(client.prototype().readTimeout()).contains(Duration.ofSeconds(5));
    }
}
