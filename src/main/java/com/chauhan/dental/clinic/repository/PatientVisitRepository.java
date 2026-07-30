package com.chauhan.dental.clinic.repository;

import java.time.LocalDate;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import com.chauhan.dental.clinic.model.PatientVisit;

@Repository
public interface PatientVisitRepository extends MongoRepository<PatientVisit, String> {

    // Advanced dynamic search matching any text field OR an exact appointment date
    @Query("{ '$or': [ " +
            "  { 'patientName': { '$regex': ?0, '$options': 'i' } }, " +
            "  { 'phoneNumber': { '$regex': ?0, '$options': 'i' } }, " +
            "  { 'email': { '$regex': ?0, '$options': 'i' } }, " +
            "  { 'appointmentDate': ?1 } " +
            "] }")
    Page<PatientVisit> searchVisits(String textKeyword, LocalDate dateKeyword, Pageable pageable);
}