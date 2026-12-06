package com.acme.shop.adapter;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

public class NotificationClient {

    private final HttpClient http = HttpClient.newHttpClient();
    private final String baseUrl;

    public NotificationClient(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public boolean send(String message) {
        var request = HttpRequest.newBuilder(URI.create(baseUrl + "/notifications"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString("{\"message\":\"" + message + "\"}"))
                .build();
        try {
            return http.send(request, HttpResponse.BodyHandlers.discarding()).statusCode() == 202;
        } catch (IOException e) {
            return false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }
}
