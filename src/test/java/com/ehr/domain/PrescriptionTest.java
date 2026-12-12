package com.ehr.domain;

import com.ehr.exception.OverdoseException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PrescriptionTest {

    private Medication paracetamol;
    private LocalDate startDate;
    private LocalDate endDate;

    @BeforeEach
    void setUp() {
        paracetamol = new Medication("Paracetamol", "Paracetamol", 4000.0);
        startDate = LocalDate.of(2026, 12, 10);
        endDate = LocalDate.of(2026, 12, 17);
    }

    @Test
    @DisplayName("Трябва да позволява създаване на рецепта с доза точно на максимума")
    void shouldAllowPrescriptionAtExactMaxDailyDose() {
        Prescription prescription = new Prescription(paracetamol, 4000.0, startDate, endDate);

        assertThat(prescription.prescribedDailyDoseMg()).isEqualTo(4000.0);
        assertThat(prescription.medication()).isEqualTo(paracetamol);
    }

    @Test
    @DisplayName("Трябва да хвърля OverdoseException при надвишаване на максималната дневна доза")
    void shouldThrowOverdoseExceptionWhenExceedingMaxDailyDose() {
        assertThatThrownBy(() -> new Prescription(paracetamol, 4000.01, startDate, endDate))
                .isInstanceOf(OverdoseException.class)
                .hasMessageContaining("Paracetamol")
                .hasMessageContaining("4000");
    }

    @Test
    @DisplayName("Трябва да хвърля IllegalArgumentException при нулева или отрицателна доза")
    void shouldThrowExceptionForNonPositiveDose() {
        assertThatThrownBy(() -> new Prescription(paracetamol, 0.0, startDate, endDate))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> new Prescription(paracetamol, -500.0, startDate, endDate))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("Трябва да хвърля IllegalArgumentException, ако крайната дата е преди началната")
    void shouldThrowExceptionWhenEndDateIsBeforeStartDate() {
        LocalDate invalidEndDate = startDate.minusDays(1);

        assertThatThrownBy(() -> new Prescription(paracetamol, 1000.0, startDate, invalidEndDate))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Крайната дата");
    }

    @Test
    @DisplayName("Трябва да отчита рецептата като активна включително на началната и крайната дата")
    void shouldCorrectlyDetermineIfActiveOnSpecificDates() {
        Prescription prescription = new Prescription(paracetamol, 1500.0, startDate, endDate);

        assertThat(prescription.isActiveOn(startDate.minusDays(1))).isFalse();
        assertThat(prescription.isActiveOn(startDate)).isTrue();
        assertThat(prescription.isActiveOn(startDate.plusDays(3))).isTrue();
        assertThat(prescription.isActiveOn(endDate)).isTrue();
        assertThat(prescription.isActiveOn(endDate.plusDays(1))).isFalse();
    }

    @Test
    @DisplayName("Трябва да разпознава всички случаи на застъпване на периоди")
    void shouldCorrectlyDetectOverlapsWithOtherPrescriptions() {
        // Базова рецепта: 10 декември - 17 декември
        Prescription base = new Prescription(paracetamol, 1000.0, startDate, endDate);

        // 1. Частично застъпване отпред (5 - 12 декември)
        Prescription partialFront = new Prescription(
                paracetamol, 1000.0, LocalDate.of(2026, 12, 5), LocalDate.of(2026, 12, 12));

        // 2. Пълно поглъщане (12 - 15 декември)
        Prescription inside = new Prescription(
                paracetamol, 1000.0, LocalDate.of(2026, 12, 12), LocalDate.of(2026, 12, 15));

        // 3. Допиране в един ден (17 - 20 декември)
        Prescription touchingEnd = new Prescription(
                paracetamol, 1000.0, LocalDate.of(2026, 12, 17), LocalDate.of(2026, 12, 20));

        // 4. Изцяло след периода (18 - 25 декември)
        Prescription strictlyAfter = new Prescription(
                paracetamol, 1000.0, LocalDate.of(2026, 12, 18), LocalDate.of(2026, 12, 25));

        assertThat(base.overlapsWith(partialFront)).isTrue();
        assertThat(base.overlapsWith(inside)).isTrue();
        assertThat(base.overlapsWith(touchingEnd)).isTrue();
        assertThat(base.overlapsWith(strictlyAfter)).isFalse();
    }
}

