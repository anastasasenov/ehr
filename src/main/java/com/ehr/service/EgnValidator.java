package com.ehr.service;

import com.ehr.exception.InvalidEgnException;
import java.time.DateTimeException;
import java.time.LocalDate;

public class EgnValidator {

    private static final int EGN_LENGTH = 10;
    private static final int[] WEIGHTS = {2, 4, 8, 5, 10, 9, 7, 3, 6};

    public void validate(String egn) {
        if (egn == null || egn.length() != EGN_LENGTH) {
            throw new InvalidEgnException("ЕГН трябва да съдържа точно 10 цифри");
        }

        for (int i = 0; i < EGN_LENGTH; i++) {
            if (!Character.isDigit(egn.charAt(i))) {
                throw new InvalidEgnException("ЕГН може да съдържа само цифри");
            }
        }

        validateBirthDate(egn);
        validateChecksum(egn);
    }

    public boolean isValid(String egn) {
        try {
            validate(egn);
            return true;
        } catch (InvalidEgnException e) {
            return false;
        }
    }

    private void validateBirthDate(String egn) {
        int yearPart = Integer.parseInt(egn.substring(0, 2));
        int monthPart = Integer.parseInt(egn.substring(2, 4));
        int day = Integer.parseInt(egn.substring(4, 6));

        int year;
        int month;

        if (monthPart >= 1 && monthPart <= 12) {
            year = 1900 + yearPart;
            month = monthPart;
        } else if (monthPart >= 21 && monthPart <= 32) {
            year = 1800 + yearPart;
            month = monthPart - 20;
        } else if (monthPart >= 41 && monthPart <= 52) {
            year = 2000 + yearPart;
            month = monthPart - 40;
        } else {
            throw new InvalidEgnException("Невалиден месец на раждане в ЕГН: " + monthPart);
        }

        try {
            LocalDate.of(year, month, day);
        } catch (DateTimeException e) {
            throw new InvalidEgnException("Несъществуваща дата на раждане в ЕГН: " + day + "." + month + "." + year, e);
        }
    }

    private void validateChecksum(String egn) {
        int sum = 0;
        for (int i = 0; i < WEIGHTS.length; i++) {
            int digit = Character.getNumericValue(egn.charAt(i));
            sum += digit * WEIGHTS[i];
        }

        int remainder = sum % 11;
        int expectedChecksum = (remainder == 10) ? 0 : remainder;
        int actualChecksum = Character.getNumericValue(egn.charAt(9));

        if (actualChecksum != expectedChecksum) {
            throw new InvalidEgnException(
                    "Невалидна контролна цифра в ЕГН. Очаквана: " + expectedChecksum + ", получена: " + actualChecksum
            );
        }
    }
}
