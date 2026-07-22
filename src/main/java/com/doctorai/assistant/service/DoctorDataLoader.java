package com.doctorai.assistant.service;

import com.doctorai.assistant.model.Doctor;
import com.doctorai.assistant.repository.DoctorRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.data.document.Metadata;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.EmbeddingStoreIngestor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.util.Arrays;
import java.util.List;

/**
 * On startup: loads src/main/resources/data/doctors.json into H2 (if the table is empty),
 * then builds a langchain4j Document per doctor and ingests it into the embedding store,
 * which powers the RAG content retriever used by DoctorAssistant.
 */
@Component
public class DoctorDataLoader implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DoctorDataLoader.class);

    @Autowired
    private DoctorRepository doctorRepository;

    @Autowired
    private EmbeddingStore<TextSegment> embeddingStore;

    @Autowired
    private EmbeddingModel embeddingModel;

    @Override
    public void run(String... args) throws Exception {
        List<Doctor> doctors;

        if (doctorRepository.count() == 0) {
            doctors = loadFromJson();
            doctorRepository.saveAll(doctors);
            log.info("Loaded {} doctors from doctors.json into H2", doctors.size());
        } else {
            doctors = doctorRepository.findAll();
            log.info("H2 already contains {} doctors, skipping JSON re-load", doctors.size());
        }

        ingestIntoEmbeddingStore(doctors);
    }

    private List<Doctor> loadFromJson() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        try (InputStream is = new ClassPathResource("data/doctors.json").getInputStream()) {
            Doctor[] arr = mapper.readValue(is, Doctor[].class);
            // ids from JSON are illustrative only; let JPA assign real identities
            Arrays.stream(arr).forEach(d -> d.setId(null));
            return Arrays.asList(arr);
        }
    }

    private void ingestIntoEmbeddingStore(List<Doctor> doctors) {
        EmbeddingStoreIngestor ingestor = EmbeddingStoreIngestor.builder()
                .embeddingStore(embeddingStore)
                .embeddingModel(embeddingModel)
                .build();

        List<dev.langchain4j.data.document.Document> documents = doctors.stream()
                .map(d -> dev.langchain4j.data.document.Document.from(
                        d.toRagText(),
                        Metadata.from("doctorId", String.valueOf(d.getId()))
                ))
                .toList();

        ingestor.ingest(documents);
        log.info("Ingested {} doctor documents into the in-memory embedding store", documents.size());
    }
}
