package com.doc.document_translate.repositories;

import com.doc.document_translate.entities.TranslationPages;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface TranslationPagesRepository extends JpaRepository<TranslationPages, UUID> {
}
