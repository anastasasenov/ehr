package com.ehr.repository;

import com.ehr.domain.Patient;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryPatientRepository implements PatientRepository {

    private final Map<String, Patient> storage = new ConcurrentHashMap<>();

    @Override
    public void save(Patient patient) {
        Objects.requireNonNull(patient, "Пациентът не може да бъде null");
        storage.put(patient.getEgn(), patient);
    }

    @Override
    public Optional<Patient> findByEgn(String egn) {
        if (egn == null || egn.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(storage.get(egn.trim()));
    }

    public void clear() {
        storage.clear();
    }

    public int count() {
        return storage.size();
    }
}
