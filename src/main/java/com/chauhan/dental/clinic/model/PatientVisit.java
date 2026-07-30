package com.chauhan.dental.clinic.model;

import java.time.LocalDate;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import lombok.Data;

@Document(collection = "patient_visits")
@Data
public class PatientVisit {
    //for automically generated unique identifier for each patient visit record
    @Id
    private String id; // MongoDB automatically handles string-based ObjectIDs

    private String patientName;
    private String phoneNumber;
    private String email;
    private LocalDate appointmentDate;
    private LocalDate nextAppointmentDates;
    private Double totalAmount;
    private Double amountPaid;
    private Double balanceAmount;
    private String clinicalAdvice;
    private String clinicalAdviceHindi;
}