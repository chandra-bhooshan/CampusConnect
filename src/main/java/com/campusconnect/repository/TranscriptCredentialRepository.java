package com.campusconnect.repository;

import com.campusconnect.model.TranscriptCredential;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface TranscriptCredentialRepository extends JpaRepository<TranscriptCredential, Long> {
    Optional<TranscriptCredential> findByCredentialId(String credentialId);
    Optional<TranscriptCredential> findByCredentialIdIgnoreCase(String credentialId);
    List<TranscriptCredential> findByStudentIdOrderByIssuedAtDesc(Long studentId);
}
