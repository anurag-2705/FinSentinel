package com.finsentinel.user.service;

import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

@Component
public class VerificationEmailSender {

    private final String verificationBaseUrl;
    private final String fromEmail;
    private final JavaMailSender mailSender;

    public VerificationEmailSender(
            @Value("${app.security.verification-base-url}")
            String verificationBaseUrl,

            @Value("${spring.mail.username:}")
            String fromEmail,

            JavaMailSender mailSender
    ) {
        this.verificationBaseUrl = verificationBaseUrl;
        this.fromEmail = fromEmail;
        this.mailSender = mailSender;
    }

    public void sendVerificationEmail(String email, String token) {

        String verificationLink =
                verificationBaseUrl + "?token=" + token;

        if (fromEmail == null || fromEmail.isBlank()) {
            System.out.println("DEVELOPMENT EMAIL VERIFICATION");
            System.out.println("Recipient: " + email);
            System.out.println("Verification link: " + verificationLink);
            return;
        }

        try {
            MimeMessage message = mailSender.createMimeMessage();

            MimeMessageHelper helper =
                    new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(fromEmail);
            helper.setTo(email);
            helper.setSubject("Verify your FinSentinel account");

            String html = """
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
                    """.formatted(verificationLink, verificationLink);

            helper.setText(html, true);

            mailSender.send(message);

            System.out.println("Verification email sent successfully.");

        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Unable to send verification email.",
                    exception
            );
        }
    }
}