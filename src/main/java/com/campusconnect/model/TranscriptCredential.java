package com.campusconnect.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "transcript_credentials")
public class TranscriptCredential {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 64)
    private String credentialId;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @Column(nullable = false)
    private LocalDateTime issuedAt;

    @Column(nullable = false)
    private Integer totalCredits;

    @Column(nullable = false)
    private Integer totalCourses;

    @Column(nullable = false, length = 128)
    private String documentHash;

    @Column(nullable = false, length = 32)
    private String status;

    public TranscriptCredential() {}

    public TranscriptCredential(String credentialId, Student student, LocalDateTime issuedAt,
                                Integer totalCredits, Integer totalCourses, String documentHash, String status) {
        this.credentialId = credentialId;
        this.student = student;
        this.issuedAt = issuedAt;
        this.totalCredits = totalCredits;
        this.totalCourses = totalCourses;
        this.documentHash = documentHash;
        this.status = status;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCredentialId() { return credentialId; }
    public void setCredentialId(String credentialId) { this.credentialId = credentialId; }

    public Student getStudent() { return student; }
    public void setStudent(Student student) { this.student = student; }

    public LocalDateTime getIssuedAt() { return issuedAt; }
    public void setIssuedAt(LocalDateTime issuedAt) { this.issuedAt = issuedAt; }

    public Integer getTotalCredits() { return totalCredits; }
    public void setTotalCredits(Integer totalCredits) { this.totalCredits = totalCredits; }

    public Integer getTotalCourses() { return totalCourses; }
    public void setTotalCourses(Integer totalCourses) { this.totalCourses = totalCourses; }

    public String getDocumentHash() { return documentHash; }
    public void setDocumentHash(String documentHash) { this.documentHash = documentHash; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
