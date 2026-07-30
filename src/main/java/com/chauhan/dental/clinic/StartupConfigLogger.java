package com.chauhan.dental.clinic;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class StartupConfigLogger {

    @Value("${spring.mail.host:}")
    private String mailHost;

    @Value("${spring.mail.port:}")
    private String mailPort;

    @Value("${spring.mail.username:}")
    private String mailUsername;

    @Value("${spring.mail.from:}")
    private String mailFrom;

    @Value("${spring.mail.password:}")
    private String mailPassword;

    @Value("${sendgrid.api.key:}")
    private String sendGridApiKey;

    @Value("${sendgrid.from:}")
    private String sendGridFrom;

    @Value("${spring.data.mongodb.uri:}")
    private String mongoUri;

    @EventListener(ApplicationReadyEvent.class)
    public void logResolvedConfig() {
        String maskedPassword = (mailPassword == null || mailPassword.isBlank()) ? "NOT SET" : "********";
        String mongoStatus = (mongoUri == null || mongoUri.isBlank()) ? "NOT SET" : "SET";
        String sendGridStatus = (sendGridApiKey == null || sendGridApiKey.isBlank()) ? "DISABLED" : "ENABLED";

        System.out.println("[STARTUP CONFIG] Mail Host=" + mailHost + " Port=" + mailPort + " Username=" + mailUsername + " From=" + mailFrom + " Password=" + maskedPassword);
        System.out.println("[STARTUP CONFIG] SendGrid=" + sendGridStatus + " SendGrid From=" + sendGridFrom);
        System.out.println("[STARTUP CONFIG] Mongo URI=" + mongoStatus);
    }
}
