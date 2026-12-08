package com.wanaia.domain.passport.repository;

import com.wanaia.domain.passport.model.DocumentPrivacyLevel;
import com.wanaia.domain.passport.model.PassportDocument;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PassportDocumentRepository extends JpaRepository<PassportDocument, Long> {
    List<PassportDocument> findByPassportId(Long passportId);
    List<PassportDocument> findByPassportIdAndPrivacyLevel(Long passportId, DocumentPrivacyLevel privacyLevel);
    List<PassportDocument> findByPassportIdAndPrivacyLevelIn(Long passportId, List<DocumentPrivacyLevel> privacyLevels);
}
