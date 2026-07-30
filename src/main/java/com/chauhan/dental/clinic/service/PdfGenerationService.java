package com.chauhan.dental.clinic.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import com.chauhan.dental.clinic.model.PatientVisit;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;

@Service
public class PdfGenerationService {

    @Autowired
    private TemplateEngine templateEngine;

    public byte[] generateInvoicePdf(PatientVisit visit) {
        // 1. Map database entity attributes to Thymeleaf Context Variables
        Context context = new Context();
        context.setVariable("visit", visit);

        // 2. Render the HTML Template inside target file "pdf-template.html" into a String string
        String renderedHtmlContent = templateEngine.process("pdf-template", context);

        // 3. Output to byte array stream via OpenPDF OpenHTMLToPDF Bridge
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        try {
            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.withHtmlContent(renderedHtmlContent, "");
            builder.toStream(outputStream);
            builder.run();
        } catch (IOException e) {
            e.printStackTrace();
        }
        return outputStream.toByteArray();
    }
}