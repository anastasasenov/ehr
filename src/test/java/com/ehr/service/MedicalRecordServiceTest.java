package com.ehr.service;

import com.ehr.domain.MedicalRecord;
import com.ehr.domain.Medication;
import com.ehr.domain.Patient;
import com.ehr.domain.Prescription;
import com.ehr.exception.AllergyConflictException;
import com.ehr.exception.InvalidEgnException;
import com.ehr.exception.PatientNotFoundException;
import com.ehr.exception.UninsuredPatientException;
import com.ehr.external.HealthInsuranceService;
import com.ehr.repository.PatientRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MedicalRecordServiceTest {

    private static final String VALID_EGN = "8506126241"; // "8506126240";
    private static final ZoneId SOFIA_ZONE = ZoneId.of("Europe/Sofia");
    private static final LocalDate FIXED_TODAY = LocalDate.of(2026, 12, 10);

    @Mock
    private PatientRepository patientRepository;

    @Mock
    private HealthInsuranceService healthInsuranceService;

    private EgnValidator egnValidator;
    private Clock fixedClock;
    private MedicalRecordService service;

    private Medication amoxicillin;
    private Medication ibuprofen;

    @BeforeEach
    void setUp() {
        egnValidator = new EgnValidator();
        Instant fixedInstant = FIXED_TODAY.atStartOfDay(SOFIA_ZONE).toInstant();
        fixedClock = Clock.fixed(fixedInstant, SOFIA_ZONE);

        service = new MedicalRecordService(
                patientRepository,
                healthInsuranceService,
                egnValidator,
                fixedClock
        );

        amoxicillin = new Medication("Ospamox", "Amoxicillin", 3000.0);
        ibuprofen = new Medication("Nurofen", "Ibuprofen", 1200.0);
    }

    @Test
    @DisplayName("Трябва да регистрира нов пациент при валидно ЕГН и липса на дубликат")
    void shouldRegisterNewPatientSuccessfully() {
        when(patientRepository.findByEgn(VALID_EGN)).thenReturn(Optional.empty());

        Patient created = service.registerPatient(VALID_EGN, "Иван Петров");

        assertThat(created.getEgn()).isEqualTo(VALID_EGN);
        assertThat(created.getFullName()).isEqualTo("Иван Петров");
        verify(patientRepository).save(created);
    }

    @Test
    @DisplayName("Трябва да хвърля InvalidEgnException и да не достъпва базата при невалидно ЕГН")
    void shouldThrowInvalidEgnExceptionWithoutTouchingRepository() {
        assertThatThrownBy(() -> service.registerPatient("1234567890", "Невалиден Пациент"))
                .isInstanceOf(InvalidEgnException.class);

        verifyNoInteractions(patientRepository);
    }

    @Test
    @DisplayName("Трябва да запише преглед и рецепта, когато пациентът е осигурен и няма конфликти")
    void shouldAddExaminationAndSavePatientWhenValid() {
        Patient patient = new Patient(VALID_EGN, "Иван Петров");
        Prescription prescription = new Prescription(
                amoxicillin, 1500.0, FIXED_TODAY, FIXED_TODAY.plusDays(7)
        );

        when(patientRepository.findByEgn(VALID_EGN)).thenReturn(Optional.of(patient));
        when(healthInsuranceService.hasActiveInsurance(VALID_EGN)).thenReturn(true);

        service.addExaminationWithPrescriptions(
                VALID_EGN,
                "Остър фарингит",
                "Д-р Георгиев",
                List.of(prescription)
        );

        assertThat(patient.getMedicalHistory()).hasSize(1);
        assertThat(patient.getMedicalHistory().get(0).getExaminationDate()).isEqualTo(FIXED_TODAY);
        verify(patientRepository).save(patient);
    }

    @Test
    @DisplayName("Трябва да хвърля PatientNotFoundException, ако пациентът не съществува")
    void shouldThrowPatientNotFoundExceptionWhenPatientMissing() {
        when(patientRepository.findByEgn(VALID_EGN)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.addExaminationWithPrescriptions(
                VALID_EGN, "Грип", "Д-р Георгиев", List.of()))
                .isInstanceOf(PatientNotFoundException.class);

        verifyNoInteractions(healthInsuranceService);
        verify(patientRepository, never()).save(any());
    }

    @Test
    @DisplayName("Трябва да блокира издаването на рецепта и да НЕ записва при липса на здравни права")
    void shouldThrowUninsuredPatientExceptionAndNotSave() {
        Patient patient = new Patient(VALID_EGN, "Иван Петров");
        Prescription prescription = new Prescription(
                ibuprofen, 800.0, FIXED_TODAY, FIXED_TODAY.plusDays(5)
        );

        when(patientRepository.findByEgn(VALID_EGN)).thenReturn(Optional.of(patient));
        when(healthInsuranceService.hasActiveInsurance(VALID_EGN)).thenReturn(false);

        assertThatThrownBy(() -> service.addExaminationWithPrescriptions(
                VALID_EGN, "Главоболие", "Д-р Николова", List.of(prescription)))
                .isInstanceOf(UninsuredPatientException.class);

        assertThat(patient.getMedicalHistory()).isEmpty();
        verify(patientRepository, never()).save(any());
    }

    @Test
    @DisplayName("Трябва да хвърля AllergyConflictException и да НЕ записва, ако пациентът е алергичен")
    void shouldThrowAllergyConflictExceptionAndNotSave() {
        Patient patient = new Patient(VALID_EGN, "Иван Петров");
        patient.addAllergy("Amoxicillin");

        Prescription dangerousPrescription = new Prescription(
                amoxicillin, 1500.0, FIXED_TODAY, FIXED_TODAY.plusDays(7)
        );

        when(patientRepository.findByEgn(VALID_EGN)).thenReturn(Optional.of(patient));
        when(healthInsuranceService.hasActiveInsurance(VALID_EGN)).thenReturn(true);

        assertThatThrownBy(() -> service.addExaminationWithPrescriptions(
                VALID_EGN, "Пневмония", "Д-р Георгиев", List.of(dangerousPrescription)))
                .isInstanceOf(AllergyConflictException.class);

        assertThat(patient.getMedicalHistory()).isEmpty();
        verify(patientRepository, never()).save(any());
    }

    @Test
    @DisplayName("Трябва да блокира дублираща се активна рецепта със същата активна съставка")
    void shouldRejectOverlappingPrescriptionWithSameActiveIngredient() {
        Patient patient = new Patient(VALID_EGN, "Иван Петров");
        Prescription existing = new Prescription(
                ibuprofen, 800.0, FIXED_TODAY.minusDays(2), FIXED_TODAY.plusDays(3)
        );
        patient.addMedicalRecord(new MedicalRecord(
                FIXED_TODAY.minusDays(2), "Травма", "Д-р Иванов", List.of(existing)
        ));

        Medication anotherIbuprofen = new Medication("Mig 400", "IBUPROFEN", 1200.0);
        Prescription overlapping = new Prescription(
                anotherIbuprofen, 400.0, FIXED_TODAY, FIXED_TODAY.plusDays(5)
        );

        when(patientRepository.findByEgn(VALID_EGN)).thenReturn(Optional.of(patient));
        when(healthInsuranceService.hasActiveInsurance(VALID_EGN)).thenReturn(true);

        assertThatThrownBy(() -> service.addExaminationWithPrescriptions(
                VALID_EGN, "Температура", "Д-р Петрова", List.of(overlapping)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("активна рецепта");

        verify(patientRepository, never()).save(any());
    }

    @Test
    @DisplayName("Трябва да връща само активните рецепти спрямо фиксирания Clock")
    void shouldReturnCurrentlyActivePrescriptionsUsingClock() {
        Patient patient = new Patient(VALID_EGN, "Иван Петров");

        // Изтекла рецепта (приключила вчера спрямо FIXED_TODAY)
        Prescription expired = new Prescription(
                amoxicillin, 1500.0, FIXED_TODAY.minusDays(10), FIXED_TODAY.minusDays(1)
        );
        // Активна рецепта (валидна днес спрямо FIXED_TODAY)
        Prescription active = new Prescription(
                ibuprofen, 800.0, FIXED_TODAY.minusDays(1), FIXED_TODAY.plusDays(4)
        );

        patient.addMedicalRecord(new MedicalRecord(
                FIXED_TODAY.minusDays(10), "Стара диагноза", "Д-р Иванов", List.of(expired)
        ));
        patient.addMedicalRecord(new MedicalRecord(
                FIXED_TODAY.minusDays(1), "Текуща диагноза", "Д-р Петрова", List.of(active)
        ));

        when(patientRepository.findByEgn(VALID_EGN)).thenReturn(Optional.of(patient));

        List<Prescription> current = service.getCurrentlyActivePrescriptions(VALID_EGN);

        assertThat(current).containsExactly(active);
    }

    @Test
    @DisplayName("Трябва да филтрира прегледите по конкретен лекар и период")
    void shouldFilterExaminationsByDoctorAndPeriod() {
        Patient patient = new Patient(VALID_EGN, "Иван Петров");

        MedicalRecord r1 = new MedicalRecord(LocalDate.of(2026, 10, 5), "Преглед 1", "Д-р Георгиев");
        MedicalRecord r2 = new MedicalRecord(LocalDate.of(2026, 11, 15), "Преглед 2", "Д-р Георгиев");
        MedicalRecord r3 = new MedicalRecord(LocalDate.of(2026, 11, 20), "Преглед 3", "Д-р Николова");
        MedicalRecord r4 = new MedicalRecord(LocalDate.of(2026, 12, 10), "Преглед 4", "Д-р Георгиев");

        patient.addMedicalRecord(r1);
        patient.addMedicalRecord(r2);
        patient.addMedicalRecord(r3);
        patient.addMedicalRecord(r4);

        when(patientRepository.findByEgn(VALID_EGN)).thenReturn(Optional.of(patient));
        List result = service.getExaminationsByDoctorAndPeriod(
            VALID_EGN,
            "д-р георгиев", // Проверка без значение от малки/главни букви
            LocalDate.of(2026, 11, 1),
            LocalDate.of(2026, 12, 10)
        );
        assertThat(result).containsExactly(r2, r4);
    }
}


