package com.ehr.external;

public interface HealthInsuranceService {

    /**
     * Проверява дали пациентът с посоченото ЕГН има непрекъснати здравноосигурителни права.
     *
     * @param egn Единен граждански номер на пациента
     * @return true, ако пациентът е здравноосигурен, иначе false
     */
    boolean hasActiveInsurance(String egn);
}
