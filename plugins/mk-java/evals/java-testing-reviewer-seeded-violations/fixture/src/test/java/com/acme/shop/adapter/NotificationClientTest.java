package com.acme.shop.adapter;

import com.github.tomakehurst.wiremock.http.Fault;
import com.github.tomakehurst.wiremock.junit5.WireMockRuntimeInfo;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Client-level test: a use case test cannot reach this case, a connection reset by the third party while it answers,
 * which the client turns into a false result.
 */
@ExtendWith(WireMockExtension.class)
class NotificationClientTest {

    @Test
    void should_return_false_when_the_connection_is_reset(WireMockRuntimeInfo wm) {
        // Arrange
        wm.getWireMock().register(post(urlEqualTo("/notifications")).willReturn(aResponse().withFault(Fault.CONNECTION_RESET_BY_PEER)));
        var client = new NotificationClient(wm.getHttpBaseUrl());

        // Act
        var sent = client.send("hello");

        // Assert
        assertThat(sent).isFalse();
    }
}
