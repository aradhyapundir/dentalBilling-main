package com.chauhan.dental.clinic.service;

import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import com.chauhan.dental.clinic.model.PatientVisit;
import com.chauhan.dental.clinic.repository.PatientVisitRepository;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class TranslationService {

    @Autowired
    private PatientVisitRepository repository;

    @Autowired
    private RestTemplate restTemplate;

    @Autowired
    private EmailService emailService; // Inject your existing email service directly here

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Async // 🚀 Fires the background email after translation is available
    public void translateAndTriggerEmail(String visitId) {
        PatientVisit visit = repository.findById(visitId).orElse(null);
        if (visit == null)
            return;

        if (visit.getClinicalAdvice() != null && !visit.getClinicalAdvice().trim().isEmpty()) {
            String normalizedAdvice = visit.getClinicalAdvice().replace("\r\n", "\n").trim();
            String translatedText = translateText(normalizedAdvice);

            if (translatedText == null || translatedText.trim().isEmpty()) {
                translatedText = normalizedAdvice;
            }

            visit.setClinicalAdviceHindi(translatedText.trim());
            visit = repository.save(visit);
            System.out.println("[ASYNC TRANSLATION] Hindi fields saved to MongoDB Atlas.");
        }

        System.out.println("[ASYNC PIPELINE] Passing execution off to EmailService...");
        emailService.sendPatientInvoiceEmail(visit);
    }

    public String translateClinicalAdvice(String advice) {
        if (advice == null || advice.trim().isEmpty()) {
            return "";
        }
        String normalizedAdvice = advice.replace("\r\n", "\n").trim();
        String translatedText = translateText(normalizedAdvice);
        return translatedText == null || translatedText.trim().isEmpty() ? normalizedAdvice : translatedText.trim();
    }

    private String translateText(String text) {
        try {
            String encodedText = URLEncoder.encode(text, StandardCharsets.UTF_8);
            String url = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=en&tl=hi&dt=t&q=" + encodedText;

            HttpHeaders headers = new HttpHeaders();
            headers.set("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64)");
            HttpEntity<Void> entity = new HttpEntity<>(headers);

            ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.GET, entity, String.class);
            String body = response.getBody();
            if (body == null) {
                return text;
            }

            Object parsed = MAPPER.readValue(body, Object.class);
            return parseGoogleResponse(parsed, text);
        } catch (Exception e) {
            System.err.println("[ASYNC TRANSLATION] Google Translate failed: " + e.getMessage());
            return text;
        }
    }

    @SuppressWarnings("unchecked")
    private String parseGoogleResponse(Object parsed, String fallback) {
        if (!(parsed instanceof List<?> outer) || outer.isEmpty()) {
            return fallback;
        }

        Object first = outer.get(0);
        if (!(first instanceof List<?> segments)) {
            return fallback;
        }

        StringBuilder result = new StringBuilder();
        for (Object segment : segments) {
            if (!(segment instanceof List<?> piece) || piece.isEmpty()) {
                continue;
            }
            Object translatedObj = piece.get(0);
            if (translatedObj instanceof String translatedSegment) {
                result.append(translatedSegment);
            }
        }
        if (result.isEmpty()) {
            return fallback;
        }
        return normalizeTranslationText(result.toString());
    }

    private String normalizeTranslationText(String text) {
        if (text == null) {
            return null;
        }
        String normalized = text.replace("\\n", "\n");
        if (normalized.contains("%0A") || normalized.contains("%0D") || normalized.contains("%0")) {
            try {
                normalized = URLDecoder.decode(normalized, StandardCharsets.UTF_8);
            } catch (IllegalArgumentException e) {
                // Fallback to manual replacement if decoding fails
                normalized = normalized.replace("%0A", "\n").replace("%0D", "\n").replace("%0", "\n");
            }
        }
        return normalized;
    }
}