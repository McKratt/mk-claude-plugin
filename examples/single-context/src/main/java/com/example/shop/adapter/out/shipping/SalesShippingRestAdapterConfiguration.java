package com.example.shop.adapter.out.shipping;

import com.example.shop.application.port.out.ShipmentRequester;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(ShippingProperties.class)
class SalesShippingRestAdapterConfiguration {

    @Bean
    ShipmentRequester shipmentRequester(RestClient.Builder restClientBuilder, ShippingProperties properties) {
        // Always start from the auto-configured builder: it carries Spring Boot's message converters,
        // request factory and global settings (spring.http.clients.*). Never RestClient.builder() or
        // a raw java.net.http.HttpClient.
        return new ShippingRestAdapter(restClientBuilder.baseUrl(properties.baseUrl()).build());
    }
}
