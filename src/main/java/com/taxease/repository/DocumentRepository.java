package com.taxease.repository;

import com.taxease.dto.enums.DocumentCategory;
import com.taxease.entity.Document;
import com.taxease.entity.FinancialYear;
import com.taxease.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DocumentRepository extends JpaRepository<Document, Long> {

    Optional<Document> findByUuid(String uuid);

    Optional<Document> findByUuidAndUser(String uuid, User user);

    List<Document> findByUserOrderByUploadedAtDesc(User user);

    List<Document> findByUserAndDocumentCategory(User user, DocumentCategory documentCategory);

    List<Document> findByUserAndFinancialYear(User user, FinancialYear financialYear);
}
