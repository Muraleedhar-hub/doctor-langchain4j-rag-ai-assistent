package com.doctorai.assistant.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "doctors")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Doctor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String firstName;
    private String lastName;
    private String specialty;
    private String state;
    private String city;
    private String hospital;
    private String phone;
    private String email;
    private Integer yearsOfExperience;
    private Double rating;

    @Column(length = 2000)
    private String bio;

    private String imageUrl;

    public String getFullName() {
        return "Dr. " + firstName + " " + lastName;
    }

    /**
     * Flattened text representation used to build RAG documents / embeddings.
     */
    public String toRagText() {
        return String.format(
                "%s is a %s based in %s, %s, practicing at %s. " +
                "They have %d years of experience and a patient rating of %.1f/5. " +
                "Contact: %s, %s. Bio: %s",
                getFullName(), specialty, city, state, hospital,
                yearsOfExperience == null ? 0 : yearsOfExperience,
                rating == null ? 0.0 : rating,
                phone, email, bio
        );
    }
}
