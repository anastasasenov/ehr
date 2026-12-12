package com.ehr.repository;

import com.ehr.domain.Patient;
import java.util.Optional;

public interface PatientRepository {

    /**
     * Записва или обновява данните за пациент в хранилището.
     *
     * @param patient Обектът на пациента за запис
     */
    void save(Patient patient);

    /**
     * Търси пациент по неговия Единен граждански номер (ЕГН).
     *
     * @param egn ЕГН на търсения пациент
     * @return Optional, съдържащ пациента, ако е намерен, или празен Optional
     */
    Optional<Patient> findByEgn(String egn);
}
