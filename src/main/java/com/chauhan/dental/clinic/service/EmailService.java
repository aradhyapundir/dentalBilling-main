package com.chauhan.dental.clinic.service;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import com.chauhan.dental.clinic.model.PatientVisit;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.mail.internet.MimeMessage;

@Service
public class EmailService {

    @Autowired
    private JavaMailSender mailSender;

    @Autowired
    private org.springframework.web.client.RestTemplate restTemplate;

    @Value("${spring.mail.from:${spring.mail.username:${USERNAME}}}")
    private String fromAddress;

    @Value("${sendgrid.api.key:}")
    private String sendGridApiKey;

    @Value("${sendgrid.from:${spring.mail.from:${spring.mail.username:${USERNAME:noreplychauhandentalclinic@gmail.com}}}}")
    private String sendGridFrom;

    @Value("${sendgrid.from-name:Chauhan Dental Clinic}")
    private String sendGridFromName;

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final String SENDGRID_URL = "https://api.sendgrid.com/v3/mail/send";

    // 🌟 Public method + Service isolation allows Spring's background thread engine
    // to work perfectly
    @Async
    public void sendPatientInvoiceEmail(PatientVisit visit) {
        if (visit.getEmail() == null || visit.getEmail().trim().isEmpty())
            return;

        boolean hasEmail = visit.getEmail() != null && !visit.getEmail().trim().isEmpty();

        if (!hasEmail) {
            System.out.println("[EMAIL BYPASSED] No email provided for patient: " + visit.getPatientName());
            return;
        }

        String nextApptString = (visit.getNextAppointmentDate() != null)
                ? "\n📅 Next Appointment Date: " + visit.getNextAppointmentDate()
                : "";

        // Make sure this matches your live production Render address
        String domainBaseUrl = "https://dentalbilling.onrender.com";

        String messageBody = String.format(
                "Hi %s, 👋\n\n" +
                        "Thanks for visiting Chauhan Dental Clinic! We care for your beautiful smiles. 😁✨\n\n" +
                        "📋 YOUR BILLING SUMMARY:\n" +
                        "----------------------------------------\n" +
                        "💰 Total Treatment Amount : Rs. %.2f\n" +
                        "💵 Paid Amount             : Rs. %.2f\n" +
                        "🚨 Outstanding Balance     : Rs. %.2f\n" +
                        "%s\n" +
                        "----------------------------------------\n\n" +
                        "🔗 Click the link below to instantly download your digital PDF invoice statement:\n" +
                        "%s/download-invoice/%s\n\n" +
                        "Take care and keep smiling! 🦷❤️\n\n" +
                        "Best Regards,\n" +
                        "Chauhan Dental Clinic 🏥",
                visit.getPatientName(), visit.getTotalAmount(), visit.getAmountPaid(),
                visit.getBalanceAmount(), nextApptString, domainBaseUrl, visit.getId());

        String downloadUrl = domainBaseUrl + "/download-invoice/" + visit.getId();
        String htmlBody = buildHtmlMessage(visit, messageBody, downloadUrl);

        try {
            if (sendGridApiKey != null && !sendGridApiKey.isBlank()) {
                System.out.println("[EMAIL ATTEMPT] Sending invoice via SendGrid to=" + visit.getEmail() + " from="
                        + sendGridFrom);
                sendEmailWithSendGrid(visit, messageBody, htmlBody);
                System.out.println("[EMAIL SUCCESS] Despatched live to " + visit.getEmail() + " via SendGrid from "
                        + sendGridFrom);
            } else {
                System.out.println(
                        "[EMAIL ATTEMPT] Sending invoice via SMTP to=" + visit.getEmail() + " from=" + fromAddress);
                sendEmailWithSmtp(visit, messageBody, htmlBody);
                System.out.println("[EMAIL SUCCESS] Despatched live to " + visit.getEmail() + " from " + fromAddress);
            }
        } catch (Exception e) {
            if (sendGridApiKey != null && !sendGridApiKey.isBlank()) {
                System.err.println("[EMAIL WARNING] SendGrid failed, falling back to SMTP: " + e.getMessage());
                e.printStackTrace();
                try {
                    sendEmailWithSmtp(visit, messageBody, htmlBody);
                    System.out.println("[EMAIL SUCCESS] Despatched live to " + visit.getEmail()
                            + " via SMTP fallback from " + fromAddress);
                    return;
                } catch (Exception fallback) {
                    e = fallback;
                }
            }
            System.err.println("[EMAIL FATAL ERROR] Email transaction failed: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private boolean isSendGridEnabled() {
        return sendGridApiKey != null && !sendGridApiKey.isBlank();
    }

    private void sendEmailWithSendGrid(PatientVisit visit, String messageBody, String htmlBody) throws Exception {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(sendGridApiKey);

        Map<String, Object> payload = Map.of(
                "personalizations", List.of(
                        Map.of(
                                "to", List.of(Map.of("email", visit.getEmail())),
                                "subject", "🦷 Medical Invoice Statement - Chauhan Dental Clinic")),
                "from", Map.of("email", sendGridFrom, "name", sendGridFromName),
                "content", List.of(
                        Map.of("type", "text/plain", "value", messageBody),
                        Map.of("type", "text/html", "value", htmlBody)));

        String json = OBJECT_MAPPER.writeValueAsString(payload);
        HttpEntity<String> entity = new HttpEntity<>(json, headers);

        ResponseEntity<String> response = restTemplate.exchange(SENDGRID_URL, HttpMethod.POST, entity, String.class);
        if (!response.getStatusCode().is2xxSuccessful()) {
            throw new IllegalStateException(
                    "SendGrid responded with " + response.getStatusCodeValue() + ": " + response.getBody());
        }
    }

    private void sendEmailWithSmtp(PatientVisit visit, String messageBody, String htmlBody) throws Exception {
        MimeMessage mimeMessage = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "utf-8");
        helper.setTo(visit.getEmail());
        helper.setFrom(fromAddress);
        helper.setSubject("🦷 Medical Invoice Statement - Chauhan Dental Clinic");
        helper.setText(messageBody, htmlBody);
        mailSender.send(mimeMessage);
    }

    private String buildHtmlMessage(PatientVisit visit, String messageBody, String downloadUrl) {
        return String.format(
                "<html><body style=\"margin:0;padding:0;font-family:Arial,Helvetica,sans-serif;background:#eef2f7;color:#102a43;\">"
                        + "<div style=\"max-width:680px;margin:0 auto;padding:20px;\">"
                        + "<div style=\"background:#ffffff;border-radius:22px;overflow:hidden;box-shadow:0 20px 60px rgba(15,23,42,0.12);\">"
                        + "<div style=\"background:#0f4ac3;padding:28px 24px;text-align:center;color:#ffffff;\">"
                        + "<img src=\"https://img.icons8.com/fluency/96/ffffff/tooth.png\" alt=\"Dental Logo\" width=\"60\" style=\"display:block;margin:0 auto 14px;\"/>"
                        + "<h1 style=\"margin:0;font-size:28px;letter-spacing:0.3px;\">Chauhan Dental Clinic</h1>"
                        + "<p style=\"margin:12px auto 0;font-size:15px;max-width:540px;color:#dbeafe;\">Your dental invoice is ready. Please download the details below.</p>"
                        + "</div>"
                        + "<div style=\"padding:28px 30px 24px;\">"
                        + "<p style=\"margin:0 0 18px;font-size:17px;font-weight:700;\">Hi %s,</p>"
                        + "<p style=\"margin:0 0 26px;font-size:15px;line-height:1.8;color:#475569;\">Thank you for visiting Chauhan Dental Clinic. Here is your billing summary and invoice download information.</p>"
                        + "<div style=\"background:#f1f5ff;border:1px solid #dbeafe;border-radius:16px;padding:22px;margin-bottom:26px;\">"
                        + "<p style=\"margin:0 0 16px;font-size:15px;font-weight:700;color:#0f172a;\">Billing Summary</p>"
                        + "<table style=\"width:100%%;border-collapse:collapse;color:#334155;font-size:15px;\">"
                        + "<tr><td style=\"padding:10px 0;\">Total Treatment Amount</td><td style=\"text-align:right;font-weight:700;\">Rs. %.2f</td></tr>"
                        + "<tr><td style=\"padding:10px 0;\">Paid Amount</td><td style=\"text-align:right;font-weight:700;\">Rs. %.2f</td></tr>"
                        + "<tr><td style=\"padding:10px 0;\">Outstanding Balance</td><td style=\"text-align:right;font-weight:700;color:#dc2626;\">Rs. %.2f</td></tr>"
                        + "</table>"
                        + "</div>"
                        + "<div style=\"background:#ffffff;border:1px solid #e2e8f0;border-radius:16px;padding:20px;margin-bottom:30px;\">"
                        + "<p style=\"margin:0;font-size:15px;font-weight:700;color:#102a43;\">Next Appointment</p>"
                        + "<p style=\"margin:8px 0 0;font-size:15px;color:#475569;\">%s</p>"
                        + "</div>"
                        + "<div style=\"text-align:center;margin-bottom:24px;\">"
                        + "<a href=\"%s\" style=\"display:inline-block;padding:14px 28px;background:#0f4ac3;color:#ffffff;text-decoration:none;border-radius:999px;font-size:16px;font-weight:700;\">Download Invoice</a>"
                        + "</div>"
                        + "<p style=\"margin:0 0 18px;font-size:14px;color:#64748b;\">If the button does not work, copy and paste the link below into your browser.</p>"
                        + "<p style=\"word-break:break-word;font-size:14px;line-height:1.7;color:#0f4ac3;\"><a href=\"%s\" style=\"color:#0f4ac3;text-decoration:none;\">%s</a></p>"
                        + "<p style=\"margin:26px 0 0;font-size:15px;color:#334155;\">We look forward to seeing you again soon. Keep smiling!</p>"
                        + "</div>"
                        + "<div style=\"background:#f8fafc;padding:18px 20px;border-top:1px solid #e2e8f0;text-align:center;color:#64748b;font-size:13px;\">"
                        + "<p style=\"margin:0;font-weight:700;\">Chauhan Dental Clinic</p>"
                        + "<p style=\"margin:6px 0 0;\">Providing trusted dental care for your smile.</p>"
                        + "</div>"
                        + "</div>"
                        + "</div>"
                        + "</body></html>",
                visit.getPatientName(), visit.getTotalAmount(), visit.getAmountPaid(), visit.getBalanceAmount(),
                visit.getNextAppointmentDate() != null ? visit.getNextAppointmentDate().toString() : "Not scheduled",
                downloadUrl, downloadUrl, downloadUrl);
    }
}