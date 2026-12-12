package com.ehr.repository;

import com.ehr.domain.Patient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InMemoryPatientRepositoryTest {

    private InMemoryPatientRepository repository;

    @BeforeEach
    void setUp() {
        repository = new InMemoryPatientRepository();
    }

    @Test
    @DisplayName("Трябва да записва пациент и да го намира по ЕГН")
    void shouldSaveAndFindPatientByEgn() {
        Patient patient = new Patient("8506126240", "Иван Петров");

        repository.save(patient);
        Optional<Patient> found = repository.findByEgn("8506126240");

        assertThat(found)
                .isPresent()
                .contains(patient);
        assertThat(found.get().getFullName()).isEqualTo("Иван Петров");
        assertThat(repository.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("Трябва да връща празен Optional при търсене на несъществуващ пациент")
    void shouldReturnEmptyOptionalWhenPatientNotFound() {
        Optional<Patient> found = repository.findByEgn("9001011234");

        assertThat(found).isEmpty();
    }

    @Test
    @DisplayName("Трябва да връща празен Optional при null или празен низ за ЕГН")
    void shouldReturnEmptyOptionalForNullOrBlankEgn() {
        assertThat(repository.findByEgn(null)).isEmpty();
        assertThat(repository.findByEgn("")).isEmpty();
        assertThat(repository.findByEgn("   ")).isEmpty();
    }

    @Test
    @DisplayName("Трябва да обновява данните при повторно записване на пациент със същото ЕГН")
    void shouldUpdateExistingPatientWhenSavedAgain() {
        Patient patient = new Patient("8506126240", "Иван Петров");
        repository.save(patient);

        patient.addAllergy("Penicillin");
        repository.save(patient);

        Optional<Patient> updated = repository.findByEgn("8506126240");
        assertThat(repository.count()).isEqualTo(1);
        assertThat(updated).isPresent();
        assertThat(updated.get().getAllergies()).containsExactly("penicillin");
    }

    @Test
    @DisplayName("Трябва да хвърля NullPointerException при опит за запис на null")
    void shouldThrowExceptionWhenSavingNullPatient() {
        assertThatThrownBy(() -> repository.save(null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    @DisplayName("Трябва да изтрива всички записи при извикване на clear()")
    void shouldClearAllPatients() {
        repository.save(new Patient("8506126240", "Иван Петров"));
        repository.save(new Patient("9203154521", "Мария Георгиева"));

        repository.clear();

        assertThat(repository.count()).isZero();
        assertThat(repository.findByEgn("8506126240")).isEmpty();
    }
}
