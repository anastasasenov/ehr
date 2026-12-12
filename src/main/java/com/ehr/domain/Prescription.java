package com.ehr.domain;

import com.ehr.exception.OverdoseException;
import java.time.LocalDate;
import java.util.Objects;

public record Prescription(
        Medication medication,
        double prescribedDailyDoseMg,
        LocalDate startDate,
        LocalDate endDate
) {
    public Prescription {
        Objects.requireNonNull(medication, "Лекарството не може да бъде null");
        Objects.requireNonNull(startDate, "Началната дата не може да бъде null");
        Objects.requireNonNull(endDate, "Крайната дата не може да бъде null");

        if (prescribedDailyDoseMg <= 0) {
            throw new IllegalArgumentException("Предписаната дневна доза трябва да бъде положително число");
        }
        if (endDate.isBefore(startDate)) {
            throw new IllegalArgumentException("Крайната дата не може да бъде преди началната дата");
        }
        if (prescribedDailyDoseMg > medication.maxDailyDoseMg()) {
            throw new OverdoseException(String.format(
                    "Предписаната доза (%.2f мг) за %s надвишава максималната дневна доза (%.2f мг)",
                    prescribedDailyDoseMg,
                    medication.name(),
                    medication.maxDailyDoseMg()
            ));
        }
    }

    public boolean isActiveOn(LocalDate date) {
        Objects.requireNonNull(date, "Датата за проверка не може да бъде null");
        return !date.isBefore(startDate) && !date.isAfter(endDate);
    }

    public boolean overlapsWith(Prescription other) {
        Objects.requireNonNull(other, "Другата рецепта не може да бъде null");
        return !this.startDate.isAfter(other.endDate) && !other.startDate.isAfter(this.endDate);
    }
}

