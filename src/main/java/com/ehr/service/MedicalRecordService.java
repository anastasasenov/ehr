package com.ehr.service;

import com.ehr.domain.MedicalRecord;
import com.ehr.domain.Patient;
import com.ehr.domain.Prescription;
import com.ehr.exception.PatientNotFoundException;
import com.ehr.exception.UninsuredPatientException;
import com.ehr.external.HealthInsuranceService;
import com.ehr.repository.PatientRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

public class MedicalRecordService {

    private final PatientRepository patientRepository;
    private final HealthInsuranceService healthInsuranceService;
    private final EgnValidator egnValidator;
    private final Clock clock;

    public MedicalRecordService(
            PatientRepository patientRepository,
            HealthInsuranceService healthInsuranceService,
            EgnValidator egnValidator,
            Clock clock
    ) {
        this.patientRepository = Objects.requireNonNull(patientRepository, "PatientRepository не може да бъде null");
        this.healthInsuranceService = Objects.requireNonNull(healthInsuranceService, "HealthInsuranceService не може да бъде null");
        this.egnValidator = Objects.requireNonNull(egnValidator, "EgnValidator не може да бъде null");
        this.clock = Objects.requireNonNull(clock, "Clock не може да бъде null");
    }

    public MedicalRecordService(
            PatientRepository patientRepository,
            HealthInsuranceService healthInsuranceService,
            EgnValidator egnValidator
    ) {
        this(patientRepository, healthInsuranceService, egnValidator, Clock.systemDefaultZone());
    }

    public Patient registerPatient(String egn, String fullName) {
        egnValidator.validate(egn);
        if (patientRepository.findByEgn(egn).isPresent()) {
            throw new IllegalStateException("Пациент с ЕГН " + egn + " вече съществува в системата");
        }
        Patient patient = new Patient(egn, fullName);
        patientRepository.save(patient);
        return patient;
    }

    public void addExaminationWithPrescriptions(
            String egn,
            String diagnosis,
            String doctorName,
            List<Prescription> prescriptions
    ) {
        Patient patient = getPatientOrThrow(egn);

        if (!healthInsuranceService.hasActiveInsurance(egn)) {
            throw new UninsuredPatientException("Пациентът с ЕГН " + egn + " няма активни здравноосигурителни права");
        }

        List<Prescription> safePrescriptions = prescriptions == null ? List.of() : prescriptions;

        for (Prescription prescription : safePrescriptions) {
            patient.validatePrescriptionSafety(prescription);
            if (patient.hasOverlappingActivePrescription(prescription)) {
                throw new IllegalStateException(
                        "Пациентът вече има активна рецепта със същата активна съставка ("
                                + prescription.medication().activeIngredient() + ") в този период"
                );
            }
        }

        LocalDate today = LocalDate.now(clock);
        MedicalRecord record = new MedicalRecord(today, diagnosis, doctorName, safePrescriptions);

        patient.addMedicalRecord(record);
        patientRepository.save(patient);
    }

    public List<Prescription> getCurrentlyActivePrescriptions(String egn) {
        Patient patient = getPatientOrThrow(egn);
        LocalDate today = LocalDate.now(clock);
        return patient.getActivePrescriptionsOn(today);
    }

    public List<Prescription> getActivePrescriptionsOnDate(String egn, LocalDate date) {
        Objects.requireNonNull(date, "Датата не може да бъде null");
        Patient patient = getPatientOrThrow(egn);
        return patient.getActivePrescriptionsOn(date);
    }

    public List<MedicalRecord> getExaminationsByDoctorAndPeriod(
            String egn,
            String doctorName,
            LocalDate fromDate,
            LocalDate toDate
    ) {
        Objects.requireNonNull(fromDate, "Началната дата не може да бъде null");
        Objects.requireNonNull(toDate, "Крайната дата не може да бъде null");
        if (doctorName == null || doctorName.isBlank()) {
            throw new IllegalArgumentException("Името на лекаря не може да бъде празно");
        }
        if (toDate.isBefore(fromDate)) {
            throw new IllegalArgumentException("Крайната дата не може да бъде преди началната");
        }

        Patient patient = getPatientOrThrow(egn);
        String targetDoctor = doctorName.trim();

        return patient.getMedicalHistory().stream()
                .filter(record -> record.getDoctorName().equalsIgnoreCase(targetDoctor))
                .filter(record -> !record.getExaminationDate().isBefore(fromDate)
                        && !record.getExaminationDate().isAfter(toDate))
                .toList();
    }

    private Patient getPatientOrThrow(String egn) {
        egnValidator.validate(egn);
        return patientRepository.findByEgn(egn)
                .orElseThrow(() -> new PatientNotFoundException("Не е намерен пациент с ЕГН: " + egn));
    }
}
