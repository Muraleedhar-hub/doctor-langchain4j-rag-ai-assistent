package com.doctorai.assistant.repository;

import com.doctorai.assistant.model.Doctor;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DoctorRepository extends JpaRepository<Doctor, Long> {

    List<Doctor> findByStateIgnoreCase(String state);

    List<Doctor> findBySpecialtyIgnoreCase(String specialty);

    List<Doctor> findBySpecialtyIgnoreCaseAndStateIgnoreCase(String specialty, String state);

    List<Doctor> findByLastNameIgnoreCaseAndFirstNameIgnoreCase(String lastName, String firstName);
}
