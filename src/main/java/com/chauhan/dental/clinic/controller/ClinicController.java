package com.chauhan.dental.clinic.controller;

import java.time.LocalDate;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.client.RestTemplate;

import com.chauhan.dental.clinic.model.PatientVisit;
import com.chauhan.dental.clinic.repository.PatientVisitRepository;
import com.chauhan.dental.clinic.service.EmailService;
import com.chauhan.dental.clinic.service.PdfGenerationService;
import com.chauhan.dental.clinic.service.TranslationService;

@Controller
@RequestMapping("/")
public class ClinicController {

    @Autowired
    private PatientVisitRepository repository;
    @Autowired
    private PdfGenerationService pdfService;
    @Autowired
    private RestTemplate restTemplate;
    @Autowired
    EmailService emailService;
    @Autowired
    TranslationService translationService;

    // Updated Main Dashboard View supporting Search & 8-item Pagination
    @GetMapping("/")
    public String viewDashboard(Model model,
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(value = "date", required = false) String dateStr,
            @RequestParam(value = "page", defaultValue = "0") int page) {

        // Enforce strict 8 items per page size limitation
        org.springframework.data.domain.Pageable pageable = org.springframework.data.domain.PageRequest.of(page, 8,
                org.springframework.data.domain.Sort.by("appointmentDate").descending());

        org.springframework.data.domain.Page<PatientVisit> visitPage;
        java.time.LocalDate searchDate = null;

        // Parse search date if provided
        if (dateStr != null && !dateStr.trim().isEmpty()) {
            try {
                searchDate = java.time.LocalDate.parse(dateStr);
            } catch (Exception e) {
                // Ignore parsing errors
            }
        }

        // Execute search or fall back to retrieving all items
        if ((search != null && !search.trim().isEmpty()) || searchDate != null) {
            String regexKeyword = (search != null) ? search.trim() : "";
            visitPage = repository.searchVisits(regexKeyword, searchDate, pageable);
        } else {
            visitPage = repository.findAll(pageable);
        }

        // Add attributes to layout context
        model.addAttribute("visits", visitPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", visitPage.getTotalPages());
        model.addAttribute("searchTerm", search);
        model.addAttribute("searchDate", dateStr);
        model.addAttribute("newVisit", new PatientVisit());

        return "dashboard";
    }

    @PostMapping("/checkout")
    public String registerCheckout(@ModelAttribute PatientVisit visit, Model model) {
        System.out.println("[CHECKOUT] Received checkout request for patient=" + visit.getPatientName() + " email=" + visit.getEmail());

        if (visit.getNextAppointmentDate() != null && visit.getNextAppointmentDate().isBefore(LocalDate.now())) {
            model.addAttribute("formError", "Next Appointment Date cannot be earlier than today.");
            model.addAttribute("newVisit", visit);
            return viewDashboard(model, null, null, 0);
        }

        // 1. Instantly calculate mathematical fields
        visit.setAppointmentDate(LocalDate.now());
        visit.setBalanceAmount(visit.getTotalAmount() - visit.getAmountPaid());
        visit.setClinicalAdviceHindi("अनुवाद किया जा रहा है... (Processing...)");

        // 2. Persist raw records instantly to MongoDB
        PatientVisit savedVisit = repository.save(visit);

        // 3. Translate the clinical advice immediately so the PDF shows Hindi text right away
        String hindiAdvice = translationService.translateClinicalAdvice(savedVisit.getClinicalAdvice());
        savedVisit.setClinicalAdviceHindi(hindiAdvice);
        savedVisit = repository.save(savedVisit);

        // 4. Send email asynchronously after the saved translation is available
        emailService.sendPatientInvoiceEmail(savedVisit);

        // 5. Instantly refresh the screen and clear all form panels!
        return "redirect:/";
    }

    // 1. GET Endpoint to fetch all entries as JSON for Postman
    @GetMapping("/api/test/all")
    @ResponseBody
    public java.util.List<PatientVisit> getAllVisitsForTesting() {
        return repository.findAll();
    }

    // 2. POST Endpoint to submit a raw JSON body from Postman
    @PostMapping("/api/test/add")
    @ResponseBody
    public PatientVisit addVisitForTesting(@RequestBody PatientVisit visit) {
        visit.setAppointmentDate(LocalDate.now());
        if (visit.getTotalAmount() != null && visit.getAmountPaid() != null) {
            visit.setBalanceAmount(visit.getTotalAmount() - visit.getAmountPaid());
        }
        return repository.save(visit);
    }

    // Direct PDF Download Endpoint
    @GetMapping("/download-invoice/{id}")
    @ResponseBody
    public org.springframework.http.ResponseEntity<byte[]> downloadInvoice(@PathVariable String id) {
        PatientVisit visit = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Invalid Visit ID: " + id));

        byte[] pdfBytes = pdfService.generateInvoicePdf(visit);

        return org.springframework.http.ResponseEntity.ok()
                .header(org.springframework.http.HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=invoice_" + id + ".pdf")
                .contentType(org.springframework.http.MediaType.APPLICATION_PDF)
                .body(pdfBytes);
    }

    @DeleteMapping("/visit/{id}")
    public ResponseEntity<Void> deleteVisit(@PathVariable String id) {
        if (!repository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        repository.deleteById(id);
        return ResponseEntity.noContent().build();
    }

}