package com.finsentinel.user.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

@Component
public class VerificationEmailSender {

    private final String verificationBaseUrl;
    private final String resendApiKey;
    private final String fromEmail;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    public VerificationEmailSender(
            @Value("${app.security.verification-base-url}")
            String verificationBaseUrl,

            @Value("${RESEND_API_KEY:}")
            String resendApiKey,

            @Value("${RESEND_FROM_EMAIL:onboarding@resend.dev}")
            String fromEmail
    ) {
        this.verificationBaseUrl = verificationBaseUrl;
        this.resendApiKey = resendApiKey;
        this.fromEmail = fromEmail;
    }

    public void sendVerificationEmail(String email, String token) {

        String verificationLink =
                verificationBaseUrl + "?token=" + token;

        if (resendApiKey == null || resendApiKey.isBlank()) {
            System.out.println("DEVELOPMENT EMAIL VERIFICATION");
            System.out.println("Recipient: " + email);
            System.out.println("Verification link: " + verificationLink);
            return;
        }

        try {
            String json = """
                    {
                      "from": "%s",
                      "to": ["%s"],
                      "subject": "Verify your FinSentinel account",
                      "html": "<h2>Welcome to FinSentinel</h2><p>Click the link below to verify your account:</p><a href=\\"%s\\">Verify Email</a><p>This link is for your account verification.</p>"
                    }
                    """.formatted(
                    escapeJson(fromEmail),
                    escapeJson(email),
                    escapeJson(verificationLink)
            );

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("https://api.resend.com/emails"))
                    .timeout(Duration.ofSeconds(20))
                    .header("Authorization", "Bearer " + resendApiKey)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            if (response.statusCode() < 200 ||
                    response.statusCode() >= 300) {
                throw new IllegalStateException(
                        "Resend email failed. HTTP status: "
                                + response.statusCode()
                );
            }

            System.out.println("Verification email sent successfully.");

        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Unable to send verification email.",
                    exception
            );
        }
    }

    private String escapeJson(String value) {
        return value.replace("\\", "\\\\")
                .replace("\"", "\\\"");
    }
}