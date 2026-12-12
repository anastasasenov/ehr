package com.ehr.domain;

import com.ehr.exception.AllergyConflictException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public class Patient {

    private final String egn;
    private final String fullName;
    private final Set<String> allergies;
    private final List<MedicalRecord> medicalHistory;

    public Patient(String egn, String fullName, Set<String> allergies, List<MedicalRecord> medicalHistory) {
        this.egn = validateNotBlank(egn, "ЕГН не може да бъде празно");
        this.fullName = validateNotBlank(fullName, "Името на пациента не може да бъде празно");
        this.allergies = new LinkedHashSet<>();
        if (allergies != null) {
            allergies.forEach(this::addAllergy);
        }
        this.medicalHistory = medicalHistory == null
                ? new ArrayList<>()
                : new ArrayList<>(medicalHistory);
    }

    public Patient(String egn, String fullName) {
        this(egn, fullName, Collections.emptySet(), Collections.emptyList());
    }

    public void addAllergy(String activeIngredient) {
        String normalized = validateNotBlank(activeIngredient, "Активната съставка на алергията не може да бъде празна");
        this.allergies.add(normalized.toLowerCase());
    }

    public boolean isAllergicTo(Medication medication) {
        Objects.requireNonNull(medication, "Лекарството не може да бъде null");
        return allergies.stream()
                .anyMatch(medication::hasActiveIngredient);
    }

    public void validatePrescriptionSafety(Prescription prescription) {
        Objects.requireNonNull(prescription, "Рецептата не може да бъде null");
        if (isAllergicTo(prescription.medication())) {
            throw new AllergyConflictException(
                    "Пациентът с ЕГН " + egn + " има алергия към активната съставка: "
                            + prescription.medication().activeIngredient()
            );
        }
    }

    public boolean hasOverlappingActivePrescription(Prescription newPrescription) {
        Objects.requireNonNull(newPrescription, "Рецептата не може да бъде null");
        return medicalHistory.stream()
                .flatMap(record -> record.getPrescriptions().stream())
                .filter(existing -> existing.medication().hasActiveIngredient(
                        newPrescription.medication().activeIngredient()))
                .anyMatch(existing -> existing.overlapsWith(newPrescription));
    }

    public void addMedicalRecord(MedicalRecord record) {
        Objects.requireNonNull(record, "Медицинският преглед не може да бъде null");
        record.getPrescriptions().forEach(this::validatePrescriptionSafety);
        this.medicalHistory.add(record);
    }

    public List<Prescription> getActivePrescriptionsOn(LocalDate date) {
        Objects.requireNonNull(date, "Датата не може да бъде null");
        return medicalHistory.stream()
                .flatMap(record -> record.getActivePrescriptionsOn(date).stream())
                .toList();
    }

    public String getEgn() {
        return egn;
    }

    public String getFullName() {
        return fullName;
    }

    public Set<String> getAllergies() {
        return Collections.unmodifiableSet(allergies);
    }

    public List<MedicalRecord> getMedicalHistory() {
        return Collections.unmodifiableList(medicalHistory);
    }

    private String validateNotBlank(String value, String errorMessage) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(errorMessage);
        }
        return value.trim();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Patient patient = (Patient) o;
        return Objects.equals(egn, patient.egn);
    }

    @Override
    public int hashCode() {
        return Objects.hash(egn);
    }
}

