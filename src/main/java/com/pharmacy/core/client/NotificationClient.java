package com.pharmacy.core.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.UUID;

@Component
public class NotificationClient {

    private final HttpClient httpClient;

    @Value("${notification.service.url}")
    private String notificationServiceUrl;

    @Value("${internal.service.secret}")
    private String internalServiceSecret;

    public NotificationClient(HttpClient httpClient) {
        this.httpClient = httpClient;
    }

    public void sendNotification(
            UUID userId,
            String notificationType,
            String title,
            String message,
            String priority,
            String jwtToken) {

        String jsonBody = """
                {
                    "userId": "%s",
                    "notificationType": "%s",
                    "title": "%s",
                    "message": "%s",
                    "priority": "%s"
                }
                """.formatted(
                userId,
                escapeJson(notificationType),
                escapeJson(title),
                escapeJson(message),
                escapeJson(priority)
        );

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(notificationServiceUrl + "/api/notifications"))
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtToken)
                .header("X-Internal-Secret", internalServiceSecret)
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                .build();

        try {
            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new IllegalStateException(
                        "Notification service returned HTTP "
                                + response.statusCode()
                );
            }

        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Could not connect to notification service",
                    exception
            );
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(
                    "Notification request was interrupted",
                    exception
            );
        }
    }

    private String escapeJson(String value) {
        return value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }
}
