package com.doc.document_translate.repositories;

import com.doc.document_translate.entities.Translation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface TranslationRepository extends JpaRepository<Translation, UUID> {
    List<Translation> findByDocumentId(UUID documentId);
}
