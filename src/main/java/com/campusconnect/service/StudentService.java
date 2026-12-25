package com.campusconnect.service;

import com.campusconnect.model.Student;
import com.campusconnect.repository.EnrollmentRepository;
import com.campusconnect.repository.StudentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Locale;

@Service
@Transactional
public class StudentService {
    private final StudentRepository repository;
    private final EnrollmentRepository enrollmentRepository;

    public StudentService(StudentRepository repository, EnrollmentRepository enrollmentRepository) {
        this.repository = repository;
        this.enrollmentRepository = enrollmentRepository;
    }

    @Transactional(readOnly = true)
    public List<Student> findAll() { return repository.findAll(); }

    @Transactional(readOnly = true)
    public List<Student> findRecent() { return repository.findTop5ByOrderByIdDesc(); }

    @Transactional(readOnly = true)
    public Student findById(Long id) {
        return repository.findById(id).orElseThrow(() -> new IllegalArgumentException("Student not found"));
    }

    @Transactional(readOnly = true)
    public boolean emailExists(String email, Long id) {
        if (email == null || email.isBlank()) {
            return false;
        }
        String normalizedEmail = normalizeEmail(email);
        return id == null
                ? repository.existsByEmailIgnoreCase(normalizedEmail)
                : repository.existsByEmailIgnoreCaseAndIdNot(normalizedEmail, id);
    }

    public Student save(Student student) {
        if (student == null) {
            throw new IllegalArgumentException("Student cannot be null");
        }
        if (student.getEmail() != null) {
            student.setEmail(normalizeEmail(student.getEmail()));
        }
        if (student.getName() != null) {
            student.setName(student.getName().trim());
        }
        if (student.getDepartment() != null) {
            student.setDepartment(student.getDepartment().trim());
        }
        return repository.save(student);
    }

    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw new IllegalArgumentException("Student not found.");
        }
        if (enrollmentRepository.existsByStudentId(id)) {
            throw new IllegalStateException("Cannot delete this student while enrollments exist.");
        }
        repository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public long count() { return repository.count(); }

    private String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }
}
