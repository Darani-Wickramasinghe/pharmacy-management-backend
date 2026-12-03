package com.pharmacy.core.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private static final Logger logger =
            LoggerFactory.getLogger(EmailService.class);

    private final ObjectProvider<JavaMailSender> mailSenderProvider;

    @Value("${app.mail.enabled:false}")
    private boolean mailEnabled;

    @Value("${app.mail.from:}")
    private String from;

    @Value("${app.mail.dev-log-links:false}")
    private boolean devLogLinks;

    public EmailService(
            ObjectProvider<JavaMailSender> mailSenderProvider) {

        this.mailSenderProvider = mailSenderProvider;
    }

    public void sendPasswordResetEmail(
            String to,
            String firstName,
            String resetLink,
            int validMinutes) {

        if (!mailEnabled) {

            if (devLogLinks) {
                logger.warn("[DEV ONLY] Mail disabled. Password reset "
                        + "link for {}: {}", to, resetLink);
            } else {
                logger.warn("Mail is disabled (app.mail.enabled=false). "
                        + "Password reset email for {} was not sent.", to);
            }

            return;
        }

        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();

        if (mailSender == null) {
            logger.error("No JavaMailSender is configured.");
            return;
        }

        SimpleMailMessage message = new SimpleMailMessage();

        if (from != null && !from.isBlank()) {
            message.setFrom(from);
        }

        message.setTo(to);
        message.setSubject("Pharmacy IMS - Reset your password");
        message.setText(
                "Hello " + (firstName == null ? "" : firstName) + ",\n\n"
                        + "We received a request to reset your password.\n"
                        + "Open the link below to choose a new password. "
                        + "It is valid for " + validMinutes
                        + " minutes and can be used once:\n\n"
                        + resetLink + "\n\n"
                        + "If you did not request this, you can ignore "
                        + "this email. Your password will not change.\n");

        try {
            mailSender.send(message);
        } catch (MailException exception) {
            // Never reveal to the caller whether sending worked.
            logger.error("Could not send password reset email: {}",
                    exception.getMessage());
        }
    }
}