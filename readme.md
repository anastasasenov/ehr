## EHR Core System (Electronic Health Record)

The EHR Core System is a zero-framework, pure Core Java application designed to manage patient medical records, prescriptions, and clinical safety validations. The system prioritizes clean structure, domain-driven design principles (Rich Domain Model), and deterministic, isolated unit testing.


### Architectural Layers

The codebase is partitioned into distinct, decoupled packages adhering to the Dependency Inversion Principle (DIP):

* com.ehr.domain (Core Domain Layer): Encapsulates business entities, value objects (Java record types), and intrinsic domain invariants (allergy checks, dosage thresholds, date overlap calculations).
* com.ehr.service (Application & Algorithmic Service Layer): Orchestrates multi-step business workflows (MedicalRecordService) and implements standalone algorithmic validation (EgnValidator).
* com.ehr.repository (Persistence Abstraction Layer): Defines the PatientRepository interface and provides a thread-safe InMemoryPatientRepository implementation backed by ConcurrentHashMap.
* com.ehr.external (External Integration Ports): Defines contracts for third-party systems (HealthInsuranceService), enabling effortless mocking during automated testing.
* com.ehr.exception (Domain Exception Hierarchy): Custom unchecked (RuntimeException) exceptions representing specific business rule violations.


### Prerequisites

* JDK 21 (Eclipse Temurin or Oracle JDK)
* Maven 3.9+
* JUnit 5, Mockito, AssertJ
* JaCoCo


### Stack

* Language & Platform: Java 21 (LTS)
* Verification Tools: JUnit 5, Mockito, AssertJ.
* Java Code Coverage: JaCoCo


### Domain Model

* Medication (Immutable Record) - Represents a pharmaceutical product and its safety ceiling.
* Prescription (Immutable Record) - Represents a prescribed medication regimen over a defined timeframe.
* MedicalRecord` (Entity) - Represents a single clinical examination and its resulting prescriptions.
* Patient (Aggregate Root) - 


### Business Rules

* Bulgarian EGN Validation (EgnValidator)
* Patient Registration ( registerPatient )
* Issuing Examinations & Prescriptions (addExaminationWithPrescriptions)
* Clinical Queries & Reporting


### Unit tests and coverage report

This core framework is consumed by the frontend and has no standalone main entry point. The tests are running on this framework to verify its behavior.

    $ mvn test

    # generated coverage report
    target/site/jacoco/index.html


### Notes

The Bulgarian EGN ( translated as 'unique citizenship number' / 'personal identification number' ) is an unreliable identifier designed by bureaucrats without proper technical foresight. It is prone to collisions (duplicates) and causes frustration for foreigners. In recent years, the EGN issuance system was reformed, and newly issued EGNs are now unique. However, individuals with duplicate EGNs still exist, and the issue will only be fully resolved naturally over time as those generations pass away.



