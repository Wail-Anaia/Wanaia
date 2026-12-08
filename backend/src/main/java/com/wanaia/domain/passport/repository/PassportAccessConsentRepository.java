package com.wanaia.domain.passport.repository;

import com.wanaia.domain.passport.model.ConsentStatus;
import com.wanaia.domain.passport.model.PassportAccessConsent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PassportAccessConsentRepository extends JpaRepository<PassportAccessConsent, Long> {
    Optional<PassportAccessConsent> findByConsentToken(String consentToken);
    List<PassportAccessConsent> findByPassportIdAndGrantorUserId(Long passportId, Long grantorUserId);
    List<PassportAccessConsent> findByPassportIdAndStatus(Long passportId, ConsentStatus status);
}
