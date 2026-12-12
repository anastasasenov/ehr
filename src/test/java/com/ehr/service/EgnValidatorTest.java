package com.ehr.service;

import com.ehr.exception.InvalidEgnException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EgnValidatorTest {

    private EgnValidator validator;

    @BeforeEach
    void setUp() {
        validator = new EgnValidator();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "8506122652", // Роден на 12.06.1985 г. (остатък от сумата = 10 -> контролна цифра 0)
            "7523169263", // Роден на 16.03.1875 г. (месец + 20 за XIX век)
            "0442296240", // Роден на 29.02.2004 г. (високосна година, месец + 40 за XXI век)
            "0041010002"  // Роден на 01.01.2000 г. (месец 41)
    })
    @DisplayName("Трябва да приема валидни български ЕГН-та за XIX, XX и XXI век")
    void shouldAcceptValidEgns(String validEgn) {
        assertThatCode(() -> validator.validate(validEgn))
                .doesNotThrowAnyException();

        assertThat(validator.isValid(validEgn)).isTrue();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
            "   ",          // Само интервали
            "123456789",    // 9 цифри (твърде късо)
            "12345678901",  // 11 цифри (твърде дълго)
            "850612624A",   // Съдържа буква
            "850612-240",   // Съдържа специален символ
            "8500126245",   // Невалиден месец 00
            "8513126245",   // Невалиден месец 13
            "8533126245",   // Невалиден месец 33
            "8553126245",   // Невалиден месец 53
            "8502306249",   // Несъществуваща дата: 30 февруари 1985 г.
            "0142296243",   // Несъществуваща дата: 29 февруари 2001 г. (невисокосна)
            "8506126240"    // Валидна дата, но грешна контролна цифра (очаква се 1, подадено 0)
    })
    @DisplayName("Трябва да отхвърля невалидни ЕГН-та и да хвърля InvalidEgnException")
    void shouldRejectInvalidEgns(String invalidEgn) {
        assertThatThrownBy(() -> validator.validate(invalidEgn))
                .isInstanceOf(InvalidEgnException.class);

        assertThat(validator.isValid(invalidEgn)).isFalse();
    }

    @Test
    @DisplayName("Трябва да съдържа ясно съобщение при грешна контролна цифра")
    void shouldProvideClearErrorMessageForInvalidChecksum() {
        assertThatThrownBy(() -> validator.validate("8506126249"))
                .isInstanceOf(InvalidEgnException.class)
                .hasMessageContaining("контролна цифра")
                .hasMessageContaining("Очаквана: 1");
    }
}
