package com.ehr.domain;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public class MedicalRecord {

    private final LocalDate examinationDate;
    private final String diagnosis;
    private final String doctorName;
    private final List<Prescription> prescriptions;

    public MedicalRecord(LocalDate examinationDate, String diagnosis, String doctorName, List<Prescription> prescriptions) {
        this.examinationDate = Objects.requireNonNull(examinationDate, "Датата на прегледа не може да бъде null");
        this.diagnosis = validateNotBlank(diagnosis, "Диагнозата не може да бъде празна");
        this.doctorName = validateNotBlank(doctorName, "Името на лекаря не може да бъде празно");
        this.prescriptions = prescriptions == null
                ? new ArrayList<>()
                : new ArrayList<>(prescriptions);
    }

    public MedicalRecord(LocalDate examinationDate, String diagnosis, String doctorName) {
        this(examinationDate, diagnosis, doctorName, Collections.emptyList());
    }

    public void addPrescription(Prescription prescription) {
        Objects.requireNonNull(prescription, "Рецептата не може да бъде null");
        this.prescriptions.add(prescription);
    }

    public List<Prescription> getActivePrescriptionsOn(LocalDate date) {
        Objects.requireNonNull(date, "Датата за проверка не може да бъде null");
        return prescriptions.stream()
                .filter(prescription -> prescription.isActiveOn(date))
                .toList();
    }

    public LocalDate getExaminationDate() {
        return examinationDate;
    }

    public String getDiagnosis() {
        return diagnosis;
    }

    public String getDoctorName() {
        return doctorName;
    }

    public List<Prescription> getPrescriptions() {
        return Collections.unmodifiableList(prescriptions);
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
        MedicalRecord that = (MedicalRecord) o;
        return Objects.equals(examinationDate, that.examinationDate)
                && Objects.equals(diagnosis, that.diagnosis)
                && Objects.equals(doctorName, that.doctorName)
                && Objects.equals(prescriptions, that.prescriptions);
    }

    @Override
    public int hashCode() {
        return Objects.hash(examinationDate, diagnosis, doctorName, prescriptions);
    }
}

