package com.ehr.domain;

import com.ehr.exception.AllergyConflictException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PatientTest {

    private Patient patient;
    private Medication amoxicillin;
    private Medication ibuprofen;

    @BeforeEach
    void setUp() {
        patient = new Patient("8506126240", "Иван Петров");
        amoxicillin = new Medication("Ospamox", "Amoxicillin", 3000.0);
        ibuprofen = new Medication("Nurofen", "Ibuprofen", 1200.0);
    }

    @Test
    @DisplayName("Трябва да нормализира алергиите в малки букви и да не допуска дубликати")
    void shouldNormalizeAllergiesAndPreventDuplicates() {
        patient.addAllergy("  Penicillin ");
        patient.addAllergy("PENICILLIN");
        patient.addAllergy("Aspirin");

        assertThat(patient.getAllergies())
                .hasSize(2)
                .containsExactlyInAnyOrder("penicillin", "aspirin");
    }

    @Test
    @DisplayName("Трябва да разпознава алергия без значение от малки и главни букви")
    void shouldDetectAllergyCaseInsensitively() {
        patient.addAllergy("amoxicillin");

        assertThat(patient.isAllergicTo(amoxicillin)).isTrue();
        assertThat(patient.isAllergicTo(ibuprofen)).isFalse();
    }

    @Test
    @DisplayName("Трябва да хвърля AllergyConflictException при опит за добавяне на преглед с алерген")
    void shouldThrowAllergyConflictExceptionWhenAddingRecordWithAllergen() {
        patient.addAllergy("AMOXICILLIN");
        Prescription dangerousPrescription = new Prescription(
                amoxicillin,
                1500.0,
                LocalDate.of(2026, 5, 1),
                LocalDate.of(2026, 5, 7)
        );
        MedicalRecord record = new MedicalRecord(
                LocalDate.of(2026, 5, 1),
                "Остър бронхит",
                "Д-р Георгиев",
                List.of(dangerousPrescription)
        );

        assertThatThrownBy(() -> patient.addMedicalRecord(record))
                .isInstanceOf(AllergyConflictException.class)
                .hasMessageContaining("Amoxicillin");

        assertThat(patient.getMedicalHistory()).isEmpty();
    }

    @Test
    @DisplayName("Трябва да засича застъпващи се рецепти със същата активна съставка")
    void shouldDetectOverlappingPrescriptionsWithSameActiveIngredient() {
        Prescription existing = new Prescription(
                ibuprofen,
                800.0,
                LocalDate.of(2026, 5, 1),
                LocalDate.of(2026, 5, 10)
        );
        MedicalRecord record = new MedicalRecord(
                LocalDate.of(2026, 5, 1),
                "Лумбаго",
                "Д-р Николова",
                List.of(existing)
        );
        patient.addMedicalRecord(record);

        // Друго търговско име, но същата активна съставка (Ibuprofen) и застъпващ се период
        Medication genericIbuprofen = new Medication("Mig 400", "IBUPROFEN", 1200.0);
        Prescription overlapping = new Prescription(
                genericIbuprofen,
                400.0,
                LocalDate.of(2026, 5, 10), // Допира се в последния ден
                LocalDate.of(2026, 5, 15)
        );

        Prescription nonOverlapping = new Prescription(
                genericIbuprofen,
                400.0,
                LocalDate.of(2026, 5, 11), // Започва след края на първата
                LocalDate.of(2026, 5, 15)
        );

        assertThat(patient.hasOverlappingActivePrescription(overlapping)).isTrue();
        assertThat(patient.hasOverlappingActivePrescription(nonOverlapping)).isFalse();
    }

    @Test
    @DisplayName("Трябва да връща само рецептите, активни на конкретната дата")
    void shouldReturnOnlyPrescriptionsActiveOnGivenDate() {
        Prescription mayPrescription = new Prescription(
                amoxicillin,
                1500.0,
                LocalDate.of(2026, 5, 1),
                LocalDate.of(2026, 5, 7)
        );
        Prescription junePrescription = new Prescription(
                ibuprofen,
                800.0,
                LocalDate.of(2026, 6, 1),
                LocalDate.of(2026, 6, 5)
        );

        patient.addMedicalRecord(new MedicalRecord(
                LocalDate.of(2026, 5, 1), "Ангина", "Д-р Иванов", List.of(mayPrescription)));
        patient.addMedicalRecord(new MedicalRecord(
                LocalDate.of(2026, 6, 1), "Травма", "Д-р Петрова", List.of(junePrescription)));

        assertThat(patient.getActivePrescriptionsOn(LocalDate.of(2026, 5, 4)))
                .containsExactly(mayPrescription);
        assertThat(patient.getActivePrescriptionsOn(LocalDate.of(2026, 5, 20)))
                .isEmpty();
    }

    @Test
    @DisplayName("Върнатите списъци с алергии и история трябва да са непроменими (unmodifiable)")
    void shouldReturnUnmodifiableCollections() {
        Patient patientWithAllergy = new Patient("8506126240", "Иван Петров", Set.of("Pollen"), List.of());

        assertThatThrownBy(() -> patientWithAllergy.getAllergies().add("dust"))
                .isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> patientWithAllergy.getMedicalHistory().clear())
                .isInstanceOf(UnsupportedOperationException.class);
    }
}

