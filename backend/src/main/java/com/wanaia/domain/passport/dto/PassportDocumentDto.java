package com.wanaia.domain.passport.dto;

import com.wanaia.domain.passport.model.DocumentPrivacyLevel;
import com.wanaia.domain.passport.model.DocumentType;

public record PassportDocumentDto(
    Long id,
    DocumentType documentType,
    DocumentPrivacyLevel privacyLevel,
    String title,
    String mimeType,
    Long fileSizeBytes,
    String sha256Hash,
    boolean isVerified
) {}
