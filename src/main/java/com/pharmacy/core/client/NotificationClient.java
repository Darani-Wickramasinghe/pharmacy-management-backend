package com.pharmacy.core.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Component
public class NotificationClient {

    private final HttpClient httpClient;
    private static final Logger logger =
            LoggerFactory.getLogger(NotificationClient.class);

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
            String priority) {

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
                .header("X-Internal-Secret", internalServiceSecret)
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                .build();

        try {
            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            if (response.statusCode() < 200 ||
                    response.statusCode() >= 300) {

                logger.warn(
                        "Notification service returned HTTP {}",
                        response.statusCode()
                );
            }

        } catch (IOException exception) {

            logger.warn(
                    "Could not connect to notification service: {}",
                    exception.getMessage()
            );

        } catch (InterruptedException exception) {

            Thread.currentThread().interrupt();

            logger.warn(
                    "Notification request was interrupted: {}",
                    exception.getMessage()
            );
        }
    }

    public boolean hasExistingNotification(
            UUID userId,
            String notificationType,
            String batchNumber) {

        return hasExistingNotification(
                userId,
                notificationType,
                batchNumber,
                0
        );
    }

    public boolean hasExistingNotification(
            UUID userId,
            String notificationType,
            String batchNumber,
            int windowDays) {

        String encodedBatchNumber = URLEncoder.encode(
                batchNumber,
                StandardCharsets.UTF_8
        );

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(
                        notificationServiceUrl
                                + "/api/notifications/exists"
                                + "?userId=" + userId
                                + "&notificationType=" + notificationType
                                + "&batchNumber=" + encodedBatchNumber
                                + "&windowDays=" + windowDays
                ))
                .header("X-Internal-Secret", internalServiceSecret)
                .POST(HttpRequest.BodyPublishers.noBody())
                .build();

        try {
            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            if (response.statusCode() >= 200 &&
                    response.statusCode() < 300) {

                return Boolean.parseBoolean(response.body());
            }

            logger.warn(
                    "Notification duplicate check returned HTTP {}",
                    response.statusCode()
            );

        } catch (IOException exception) {

            logger.warn(
                    "Could not check existing notification: {}",
                    exception.getMessage()
            );

        } catch (InterruptedException exception) {

            Thread.currentThread().interrupt();

            logger.warn(
                    "Duplicate notification check was interrupted: {}",
                    exception.getMessage()
            );
        }

        return false;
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