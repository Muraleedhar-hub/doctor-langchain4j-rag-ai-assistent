package com.doctorai.assistant.controller;

import com.doctorai.assistant.model.Doctor;
import com.doctorai.assistant.repository.DoctorRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/doctors")
@CrossOrigin
public class DoctorController {

    @Autowired
    private DoctorRepository doctorRepository;

    @GetMapping
    public List<Doctor> all() {
        return doctorRepository.findAll();
    }

    @GetMapping("/{id}")
    public Doctor byId(@PathVariable Long id) {
        return doctorRepository.findById(id).orElse(null);
    }

    @GetMapping("/state/{state}")
    public List<Doctor> byState(@PathVariable String state) {
        return doctorRepository.findByStateIgnoreCase(state);
    }

    @GetMapping("/specialty/{specialty}")
    public List<Doctor> bySpecialty(@PathVariable String specialty) {
        return doctorRepository.findBySpecialtyIgnoreCase(specialty);
    }
}
