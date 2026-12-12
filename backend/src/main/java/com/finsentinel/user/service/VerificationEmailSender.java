package com.finsentinel.user.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Component
public class VerificationEmailSender {

    private final String verificationBaseUrl;
    private final String fromEmail;
    private final String apiKey;
    private final RestClient restClient;
    private final boolean production;

    public VerificationEmailSender(
            @Value("${app.security.verification-base-url}")
            String verificationBaseUrl,

            @Value("${spring.mail.username:}")
            String fromEmail,

            @Value("${BREVO_API_KEY:}")
            String apiKey,

            Environment environment
    ) {
        this.verificationBaseUrl = verificationBaseUrl;
        this.fromEmail = fromEmail;
        this.apiKey = apiKey;
        this.production = environment.matchesProfiles("prod");
        this.restClient = RestClient.create();
    }

    public void sendVerificationEmail(String email, String token) {

        if (apiKey == null || apiKey.isBlank()) {
            if (production) {
                throw new IllegalStateException(
                        "Brevo API key is not configured."
                );
            }

            System.out.println(
                    "Brevo API key not configured. Skipping email in non-production environment."
            );
            return;
        }

        if (fromEmail == null || fromEmail.isBlank()) {
            throw new IllegalStateException(
                    "Verification sender email is not configured."
            );
        }

        String verificationLink =
                verificationBaseUrl + "?token=" + token;

        Map<String, Object> requestBody = Map.of(
                "sender", Map.of(
                        "name", "FinSentinel",
                        "email", fromEmail
                ),
                "to", List.of(
                        Map.of("email", email)
                ),
                "subject", "Verify your FinSentinel account",
                "htmlContent", """
                        <h2>Welcome to FinSentinel</h2>
                        <p>Click the button below to verify your account:</p>
                        <p>
                            <a href="%s"
                               style="background-color:#2563eb;color:white;
                               padding:12px 20px;text-decoration:none;
                               border-radius:6px;">
                               Verify Email
                            </a>
                        </p>
                        <p>If the button does not work, copy this link:</p>
                        <p>%s</p>
                        """.formatted(verificationLink, verificationLink)
        );

        restClient.post()
                .uri("https://api.brevo.com/v3/smtp/email")
                .header("api-key", apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(requestBody)
                .retrieve()
                .toBodilessEntity();

        System.out.println("Verification email sent successfully via Brevo.");
    }
}
